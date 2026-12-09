package org.hddq.dotfilter.xposed

import android.content.SharedPreferences
import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import org.hddq.dotfilter.data.PrefsContract
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

class DotFilterModule : XposedModule() {

    companion object {
        private const val TAG = "DotFilter"
        private const val APP_OPS_MONITOR_CLASS =
            "com.android.systemui.privacy.AppOpsPrivacyItemMonitor"
        private const val APP_OP_ITEM_CLASS =
            "com.android.systemui.appops.AppOpItem"
        private const val PRIVACY_ITEM_CONTROLLER_CLASS =
            "com.android.systemui.privacy.PrivacyItemController"
        private const val PRIVACY_ITEM_CLASS =
            "com.android.systemui.privacy.PrivacyItem"
        private const val PRIVACY_APPLICATION_CLASS =
            "com.android.systemui.privacy.PrivacyApplication"
    }

    private val initialized = AtomicBoolean(false)

    @Volatile
    private var moduleEnabled: Boolean = true

    @Volatile
    private var blockedLocation: Set<String> = emptySet()

    @Volatile
    private var blockedCamera: Set<String> = emptySet()

    @Volatile
    private var blockedMicrophone: Set<String> = emptySet()

    @Volatile
    private var monitorRef: WeakReference<Any>? = null

    @Volatile
    private var dispatchChangedMethod: Method? = null

    // Keep strong references to remote prefs & listener so they are never GC'd
    private var remotePrefs: SharedPreferences? = null
    private var prefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    private var privacyTypeField: Field? = null
    private var applicationField: Field? = null
    private var packageNameField: Field? = null

    private var getPrivacyTypeMethod: Method? = null
    private var getApplicationMethod: Method? = null
    private var getPackageNameMethod: Method? = null

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        log(
            Log.INFO,
            TAG,
            "Loaded in ${param.processName} on $frameworkName($frameworkVersionCode) API $apiVersion"
        )
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (!param.isFirstPackage || param.packageName != PrefsContract.TARGET_SYSTEMUI_PACKAGE) {
            return
        }
        if (!initialized.compareAndSet(false, true)) {
            return
        }

        setupRemotePreferences()
        resolvePrivacyItemAccessors(param.classLoader)
        hookAppOpsPrivacyItemMonitor(param.classLoader)
        hookPrivacyItemController(param.classLoader)
    }

    private fun setupRemotePreferences() {
        try {
            val prefs = getRemotePreferences(PrefsContract.PREFS_NAME)
            remotePrefs = prefs
            reloadPreferences(prefs)

            val listener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPrefs, _ ->
                reloadPreferences(sharedPrefs)
                triggerMonitorRefresh()
            }
            prefsListener = listener
            prefs.registerOnSharedPreferenceChangeListener(listener)
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "Failed to initialize remote preferences", t)
        }
    }

    private fun reloadPreferences(prefs: SharedPreferences) {
        moduleEnabled = prefs.getBoolean(PrefsContract.KEY_ENABLED, true)
        blockedLocation = prefs.getStringSet(PrefsContract.KEY_BLOCKED_LOCATION, emptySet())
            ?.toSet() ?: emptySet()
        blockedCamera = prefs.getStringSet(PrefsContract.KEY_BLOCKED_CAMERA, emptySet())
            ?.toSet() ?: emptySet()
        blockedMicrophone = prefs.getStringSet(PrefsContract.KEY_BLOCKED_MICROPHONE, emptySet())
            ?.toSet() ?: emptySet()

        log(
            Log.INFO,
            TAG,
            "Reloaded rules: enabled=$moduleEnabled, " +
                "loc=$blockedLocation, cam=$blockedCamera, mic=$blockedMicrophone"
        )
    }

    private fun triggerMonitorRefresh() {
        val monitor = monitorRef?.get() ?: return
        val method = dispatchChangedMethod ?: return
        try {
            getInvoker(method).invoke(monitor)
        } catch (t: Throwable) {
            log(Log.WARN, TAG, "Could not trigger immediate monitor refresh", t)
        }
    }

    private fun resolvePrivacyItemAccessors(classLoader: ClassLoader) {
        try {
            val privacyItemClass = Class.forName(PRIVACY_ITEM_CLASS, false, classLoader)
            val privacyAppClass = Class.forName(PRIVACY_APPLICATION_CLASS, false, classLoader)

            privacyTypeField = runCatching {
                privacyItemClass.getDeclaredField("privacyType").apply { isAccessible = true }
            }.getOrNull()
            applicationField = runCatching {
                privacyItemClass.getDeclaredField("application").apply { isAccessible = true }
            }.getOrNull()
            packageNameField = runCatching {
                privacyAppClass.getDeclaredField("packageName").apply { isAccessible = true }
            }.getOrNull()

            if (privacyTypeField == null) {
                getPrivacyTypeMethod = runCatching {
                    privacyItemClass.getDeclaredMethod("getPrivacyType").apply { isAccessible = true }
                }.getOrNull()
            }
            if (applicationField == null) {
                getApplicationMethod = runCatching {
                    privacyItemClass.getDeclaredMethod("getApplication").apply { isAccessible = true }
                }.getOrNull()
            }
            if (packageNameField == null) {
                getPackageNameMethod = runCatching {
                    privacyAppClass.getDeclaredMethod("getPackageName").apply { isAccessible = true }
                }.getOrNull()
            }

            log(
                Log.INFO,
                TAG,
                "Resolved PrivacyItem accessors: " +
                    "typeField=${privacyTypeField != null}, " +
                    "appField=${applicationField != null}, " +
                    "pkgField=${packageNameField != null}"
            )
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "Failed to resolve PrivacyItem accessors", t)
        }
    }

    private fun hookAppOpsPrivacyItemMonitor(classLoader: ClassLoader) {
        try {
            val monitorClass = Class.forName(APP_OPS_MONITOR_CLASS, false, classLoader)
            val appOpItemClass = Class.forName(APP_OP_ITEM_CLASS, false, classLoader)

            dispatchChangedMethod = runCatching {
                monitorClass.getDeclaredMethod("dispatchOnPrivacyItemsChanged").apply {
                    isAccessible = true
                }
            }.getOrNull()

            val toPrivacyItemLocked = monitorClass.getDeclaredMethod(
                "toPrivacyItemLocked",
                appOpItemClass
            )

            hook(toPrivacyItemLocked).intercept { chain ->
                val target = chain.thisObject
                if (target != null && monitorRef?.get() !== target) {
                    monitorRef = WeakReference(target)
                }

                val item = chain.proceed() ?: return@intercept null
                if (moduleEnabled && hasAnyBlockedRules() && shouldBlockItem(item)) {
                    return@intercept null
                }
                item
            }

            log(Log.INFO, TAG, "Hooked AppOpsPrivacyItemMonitor.toPrivacyItemLocked successfully")
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "Failed to hook AppOpsPrivacyItemMonitor", t)
        }
    }

    private fun hookPrivacyItemController(classLoader: ClassLoader) {
        try {
            val controllerClass = Class.forName(PRIVACY_ITEM_CONTROLLER_CLASS, false, classLoader)

            // R8-friendly: match getPrivacyList$...() returning List
            val getPrivacyListMethod = controllerClass.declaredMethods.firstOrNull { method ->
                method.name.startsWith("getPrivacyList") &&
                    method.parameterCount == 0 &&
                    List::class.java.isAssignableFrom(method.returnType)
            }

            if (getPrivacyListMethod != null) {
                hook(getPrivacyListMethod).intercept { chain ->
                    val result = chain.proceed()
                    if (!moduleEnabled || !hasAnyBlockedRules()) {
                        return@intercept result
                    }
                    val list = result as? List<*> ?: return@intercept result
                    list.filterNot { item -> shouldBlockItem(item) }
                }
                log(Log.INFO, TAG, "Hooked PrivacyItemController.${getPrivacyListMethod.name} successfully")
            } else {
                log(Log.WARN, TAG, "Could not find getPrivacyList method on PrivacyItemController")
            }
        } catch (t: Throwable) {
            log(Log.ERROR, TAG, "Failed to hook PrivacyItemController", t)
        }
    }

    private fun hasAnyBlockedRules(): Boolean {
        return blockedLocation.isNotEmpty() ||
            blockedCamera.isNotEmpty() ||
            blockedMicrophone.isNotEmpty()
    }

    private fun shouldBlockItem(item: Any?): Boolean {
        if (item == null) return false
        return try {
            val privacyTypeObj = privacyTypeField?.get(item)
                ?: getPrivacyTypeMethod?.invoke(item)
            val privacyType = privacyTypeObj as? Enum<*> ?: return false

            val appObj = applicationField?.get(item)
                ?: getApplicationMethod?.invoke(item)
                ?: return false

            val packageName = (packageNameField?.get(appObj)
                ?: getPackageNameMethod?.invoke(appObj)) as? String
                ?: return false

            when (privacyType.name) {
                "TYPE_LOCATION" -> packageName in blockedLocation
                "TYPE_CAMERA" -> packageName in blockedCamera
                "TYPE_MICROPHONE" -> packageName in blockedMicrophone
                else -> false
            }
        } catch (t: Throwable) {
            log(Log.WARN, TAG, "Failed inspecting PrivacyItem", t)
            false
        }
    }
}
