package org.hddq.dotfilter.ui

import android.Manifest
import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.libxposed.service.XposedService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.hddq.dotfilter.DotFilterApp
import org.hddq.dotfilter.data.BlacklistRepository
import org.hddq.dotfilter.data.BlacklistSnapshot
import org.hddq.dotfilter.data.PrefsContract
import org.hddq.dotfilter.data.PrivacySensor
import org.hddq.dotfilter.debug.DemoDataProvider

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val requestsLocation: Boolean,
    val requestsCamera: Boolean,
    val requestsMicrophone: Boolean,
) {
    val requestsAnySensor: Boolean
        get() = requestsLocation || requestsCamera || requestsMicrophone
}

enum class AppFilterMode(val label: String) {
    ALL("All"),
    FILTERED("Hidden"),
    LOCATION("Location"),
}

sealed interface FrameworkStatus {
    data object Disconnected : FrameworkStatus
    data class Connected(
        val frameworkName: String,
        val frameworkVersion: String,
        val apiVersion: Int,
        val isSystemUiInScope: Boolean,
        val isSystemUiHooked: Boolean,
    ) : FrameworkStatus
}

data class DotFilterUiState(
    val isLoadingApps: Boolean = true,
    val frameworkStatus: FrameworkStatus = FrameworkStatus.Disconnected,
    val blacklist: BlacklistSnapshot = BlacklistSnapshot(),
    val searchQuery: String = "",
    val filterMode: AppFilterMode = AppFilterMode.ALL,
    val showSystemApps: Boolean = false,
    val sensorApps: List<InstalledAppItem> = emptyList(),
    val otherApps: List<InstalledAppItem> = emptyList(),
    val totalInstalledCount: Int = 0,
    val scopeMessage: String? = null,
    val isDemoMode: Boolean = false,
)

class DotFilterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BlacklistRepository(application)

    private val allApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    private val isLoadingApps = MutableStateFlow(true)
    private val blacklist = MutableStateFlow(repository.loadLocal())
    private val searchQuery = MutableStateFlow("")
    private val filterMode = MutableStateFlow(AppFilterMode.ALL)
    private val showSystemApps = MutableStateFlow(false)
    private val scopeRefreshTick = MutableStateFlow(0)
    private val scopeMessage = MutableStateFlow<String?>(null)
    private val demoMode = MutableStateFlow(false)
    private val demoBlacklist = MutableStateFlow(DemoDataProvider.initialBlacklist)

    private val frameworkStatus: StateFlow<FrameworkStatus> =
        combine(DotFilterApp.xposedService, scopeRefreshTick) { service, _ ->
            if (service == null) {
                FrameworkStatus.Disconnected
            } else {
                val scope = runCatching { service.scope }.getOrDefault(emptyList())
                val isHooked = if (service.apiVersion >= 102) {
                    runCatching {
                        service.runningTargets.any {
                            it.processName == PrefsContract.TARGET_SYSTEMUI_PACKAGE
                        }
                    }.getOrDefault(true)
                } else {
                    true
                }
                FrameworkStatus.Connected(
                    frameworkName = service.frameworkName,
                    frameworkVersion = service.frameworkVersion,
                    apiVersion = service.apiVersion,
                    isSystemUiInScope = PrefsContract.TARGET_SYSTEMUI_PACKAGE in scope,
                    isSystemUiHooked = isHooked,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, FrameworkStatus.Disconnected)

    private val realUiState: StateFlow<DotFilterUiState> = combine(
        combine(isLoadingApps, allApps, blacklist, frameworkStatus) { loading, apps, rules, status ->
            Quad(loading, apps, rules, status)
        },
        combine(searchQuery, filterMode, showSystemApps, scopeMessage) { query, mode, sys, msg ->
            Quad(query, mode, sys, msg)
        },
    ) { left, right ->
        val (loading, apps, rules, status) = left
        val (query, mode, includeSystem, msg) = right
        val trimmedQuery = query.trim().lowercase()

        val filtered = apps.filter { app ->
            val hasRule = rules.hasAnyRule(app.packageName)
            val matchesSystem = includeSystem || !app.isSystemApp || hasRule
            val matchesMode = when (mode) {
                AppFilterMode.ALL -> true
                AppFilterMode.FILTERED -> hasRule
                AppFilterMode.LOCATION -> app.requestsLocation ||
                    rules.isBlocked(app.packageName, PrivacySensor.LOCATION)
            }
            val matchesQuery = trimmedQuery.isEmpty() ||
                app.label.lowercase().contains(trimmedQuery) ||
                app.packageName.lowercase().contains(trimmedQuery)

            matchesSystem && matchesMode && matchesQuery
        }
        val (sensorApps, otherApps) = partitionAndSortApps(filtered, rules)

        DotFilterUiState(
            isLoadingApps = loading,
            frameworkStatus = status,
            blacklist = rules,
            searchQuery = query,
            filterMode = mode,
            showSystemApps = includeSystem,
            sensorApps = sensorApps,
            otherApps = otherApps,
            totalInstalledCount = apps.size,
            scopeMessage = msg,
            isDemoMode = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DotFilterUiState())

    val uiState: StateFlow<DotFilterUiState> = combine(
        realUiState,
        demoMode,
        demoBlacklist,
    ) { real, isDemo, demoRules ->
        if (!isDemo || !DemoDataProvider.isSupported) {
            real
        } else {
            val trimmedQuery = real.searchQuery.trim().lowercase()
            val filteredDemoApps = DemoDataProvider.apps.filter { app ->
                trimmedQuery.isEmpty() ||
                    app.label.lowercase().contains(trimmedQuery) ||
                    app.packageName.lowercase().contains(trimmedQuery)
            }
            val (demoSensorApps, demoOtherApps) = partitionAndSortApps(
                filteredDemoApps,
                demoRules,
            )
            DotFilterUiState(
                isLoadingApps = false,
                frameworkStatus = DemoDataProvider.frameworkStatus,
                blacklist = demoRules,
                searchQuery = real.searchQuery,
                filterMode = real.filterMode,
                showSystemApps = real.showSystemApps,
                sensorApps = demoSensorApps,
                otherApps = demoOtherApps,
                totalInstalledCount = DemoDataProvider.apps.size,
                scopeMessage = null,
                isDemoMode = true,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DotFilterUiState())

    init {
        loadInstalledApps()
        observeServiceSync()
    }

    private fun observeServiceSync() {
        viewModelScope.launch {
            DotFilterApp.xposedService.collect { service ->
                if (service != null) {
                    val synced = withContext(Dispatchers.IO) {
                        runCatching { repository.syncWithRemote(service) }.getOrNull()
                    }
                    if (synced != null) {
                        blacklist.value = synced
                    }
                }
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            isLoadingApps.value = true
            val loaded = withContext(Dispatchers.IO) {
                val pm = getApplication<Application>().packageManager
                val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
                packages.mapNotNull { pkg ->
                    val appInfo = pkg.applicationInfo ?: return@mapNotNull null
                    if (pkg.packageName == getApplication<Application>().packageName) {
                        return@mapNotNull null
                    }
                    val perms = pkg.requestedPermissions?.toSet().orEmpty()
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

                    InstalledAppItem(
                        packageName = pkg.packageName,
                        label = appInfo.loadLabel(pm).toString().takeIf { it.isNotBlank() }
                            ?: pkg.packageName,
                        isSystemApp = isSystem,
                        requestsLocation = Manifest.permission.ACCESS_FINE_LOCATION in perms ||
                            Manifest.permission.ACCESS_COARSE_LOCATION in perms ||
                            Manifest.permission.ACCESS_BACKGROUND_LOCATION in perms,
                        requestsCamera = Manifest.permission.CAMERA in perms,
                        requestsMicrophone = Manifest.permission.RECORD_AUDIO in perms,
                    )
                }
            }
            allApps.value = loaded
            isLoadingApps.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun updateFilterMode(mode: AppFilterMode) {
        filterMode.value = mode
    }

    fun toggleShowSystemApps() {
        showSystemApps.value = !showSystemApps.value
    }

    fun setDemoMode(enabled: Boolean) {
        if (!DemoDataProvider.isSupported) return
        if (enabled) {
            demoBlacklist.value = DemoDataProvider.initialBlacklist
        }
        demoMode.value = enabled
    }

    fun toggleDemoMode() {
        setDemoMode(!demoMode.value)
    }

    fun toggleMasterEnabled(enabled: Boolean) {
        if (demoMode.value) {
            demoBlacklist.value = demoBlacklist.value.copy(enabled = enabled)
            return
        }
        val updated = blacklist.value.copy(enabled = enabled)
        blacklist.value = updated
        persist(updated)
    }

    fun toggleSensor(packageName: String, sensor: PrivacySensor) {
        if (demoMode.value) {
            val current = demoBlacklist.value
            demoBlacklist.value = when (sensor) {
                PrivacySensor.LOCATION -> current.copy(
                    blockedLocation = current.blockedLocation.toggled(packageName)
                )
                PrivacySensor.CAMERA -> current.copy(
                    blockedCamera = current.blockedCamera.toggled(packageName)
                )
                PrivacySensor.MICROPHONE -> current.copy(
                    blockedMicrophone = current.blockedMicrophone.toggled(packageName)
                )
            }
            return
        }
        val current = blacklist.value
        val updated = when (sensor) {
            PrivacySensor.LOCATION -> current.copy(
                blockedLocation = current.blockedLocation.toggled(packageName)
            )
            PrivacySensor.CAMERA -> current.copy(
                blockedCamera = current.blockedCamera.toggled(packageName)
            )
            PrivacySensor.MICROPHONE -> current.copy(
                blockedMicrophone = current.blockedMicrophone.toggled(packageName)
            )
        }
        blacklist.value = updated
        persist(updated)
    }

    fun setAllSensors(packageName: String, hidden: Boolean) {
        if (demoMode.value) {
            val current = demoBlacklist.value
            demoBlacklist.value = if (hidden) {
                current.copy(
                    blockedLocation = current.blockedLocation + packageName,
                    blockedCamera = current.blockedCamera + packageName,
                    blockedMicrophone = current.blockedMicrophone + packageName,
                )
            } else {
                current.copy(
                    blockedLocation = current.blockedLocation - packageName,
                    blockedCamera = current.blockedCamera - packageName,
                    blockedMicrophone = current.blockedMicrophone - packageName,
                )
            }
            return
        }
        val current = blacklist.value
        val updated = if (hidden) {
            current.copy(
                blockedLocation = current.blockedLocation + packageName,
                blockedCamera = current.blockedCamera + packageName,
                blockedMicrophone = current.blockedMicrophone + packageName,
            )
        } else {
            current.copy(
                blockedLocation = current.blockedLocation - packageName,
                blockedCamera = current.blockedCamera - packageName,
                blockedMicrophone = current.blockedMicrophone - packageName,
            )
        }
        blacklist.value = updated
        persist(updated)
    }

    fun clearAllRules() {
        val updated = blacklist.value.copy(
            blockedLocation = emptySet(),
            blockedCamera = emptySet(),
            blockedMicrophone = emptySet(),
        )
        blacklist.value = updated
        persist(updated)
    }

    fun requestSystemUiScope() {
        val service = DotFilterApp.xposedService.value ?: return
        service.requestScope(
            listOf(PrefsContract.TARGET_SYSTEMUI_PACKAGE),
            object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: List<String>) {
                    scopeRefreshTick.value += 1
                    scopeMessage.value = "SystemUI added to scope. Restart SystemUI or reboot if needed."
                }

                override fun onScopeRequestFailed(message: String) {
                    scopeRefreshTick.value += 1
                    scopeMessage.value = "Scope request failed: $message"
                }
            }
        )
    }

    fun clearScopeMessage() {
        scopeMessage.value = null
    }

    fun refreshFrameworkStatus() {
        scopeRefreshTick.value += 1
    }

    private fun persist(snapshot: BlacklistSnapshot) {
        val service = DotFilterApp.xposedService.value
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.save(snapshot, service)
            } catch (_: Throwable) {
            }
        }
    }

    private fun partitionAndSortApps(
        apps: List<InstalledAppItem>,
        rules: BlacklistSnapshot,
    ): Pair<List<InstalledAppItem>, List<InstalledAppItem>> =
        apps.sortedWith(
            compareByDescending<InstalledAppItem> { rules.hasAnyRule(it.packageName) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
                .thenBy { it.packageName }
        ).partition { app ->
            app.requestsAnySensor || rules.hasAnyRule(app.packageName)
        }

    private fun Set<String>.toggled(item: String): Set<String> =
        if (item in this) this - item else this + item

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
