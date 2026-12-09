package org.hddq.dotfilter.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.libxposed.service.XposedService

data class BlacklistSnapshot(
    val enabled: Boolean = true,
    val blockedLocation: Set<String> = emptySet(),
    val blockedCamera: Set<String> = emptySet(),
    val blockedMicrophone: Set<String> = emptySet(),
) {
    fun isBlocked(packageName: String, sensor: PrivacySensor): Boolean = when (sensor) {
        PrivacySensor.LOCATION -> packageName in blockedLocation
        PrivacySensor.CAMERA -> packageName in blockedCamera
        PrivacySensor.MICROPHONE -> packageName in blockedMicrophone
    }

    fun hasAnyRule(packageName: String): Boolean =
        packageName in blockedLocation ||
            packageName in blockedCamera ||
            packageName in blockedMicrophone

    fun totalHiddenCount(): Int =
        blockedLocation.size + blockedCamera.size + blockedMicrophone.size
}

class BlacklistRepository(context: Context) {

    private val localPrefs: SharedPreferences =
        context.getSharedPreferences(PrefsContract.LOCAL_PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLocal(): BlacklistSnapshot = readFrom(localPrefs)

    fun syncWithRemote(service: XposedService): BlacklistSnapshot {
        val remotePrefs = service.getRemotePreferences(PrefsContract.PREFS_NAME)
        val hasRemoteData = remotePrefs.contains(PrefsContract.KEY_ENABLED) ||
            remotePrefs.contains(PrefsContract.KEY_BLOCKED_LOCATION) ||
            remotePrefs.contains(PrefsContract.KEY_BLOCKED_CAMERA) ||
            remotePrefs.contains(PrefsContract.KEY_BLOCKED_MICROPHONE)

        return if (hasRemoteData) {
            val snapshot = readFrom(remotePrefs)
            writeTo(localPrefs, snapshot)
            snapshot
        } else {
            val local = readFrom(localPrefs)
            writeTo(remotePrefs, local)
            local
        }
    }

    fun save(snapshot: BlacklistSnapshot, service: XposedService?) {
        writeTo(localPrefs, snapshot)
        service?.let {
            val remotePrefs = it.getRemotePreferences(PrefsContract.PREFS_NAME)
            writeTo(remotePrefs, snapshot)
        }
    }

    private fun readFrom(prefs: SharedPreferences): BlacklistSnapshot = BlacklistSnapshot(
        enabled = prefs.getBoolean(PrefsContract.KEY_ENABLED, true),
        blockedLocation = prefs.getStringSet(PrefsContract.KEY_BLOCKED_LOCATION, emptySet())
            ?.toSet() ?: emptySet(),
        blockedCamera = prefs.getStringSet(PrefsContract.KEY_BLOCKED_CAMERA, emptySet())
            ?.toSet() ?: emptySet(),
        blockedMicrophone = prefs.getStringSet(PrefsContract.KEY_BLOCKED_MICROPHONE, emptySet())
            ?.toSet() ?: emptySet(),
    )

    private fun writeTo(prefs: SharedPreferences, snapshot: BlacklistSnapshot) {
        prefs.edit {
            putBoolean(PrefsContract.KEY_ENABLED, snapshot.enabled)
            putStringSet(PrefsContract.KEY_BLOCKED_LOCATION, HashSet(snapshot.blockedLocation))
            putStringSet(PrefsContract.KEY_BLOCKED_CAMERA, HashSet(snapshot.blockedCamera))
            putStringSet(PrefsContract.KEY_BLOCKED_MICROPHONE, HashSet(snapshot.blockedMicrophone))
        }
    }
}
