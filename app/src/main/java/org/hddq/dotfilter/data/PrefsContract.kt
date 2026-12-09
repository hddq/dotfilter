package org.hddq.dotfilter.data

enum class PrivacySensor(val prefKey: String, val systemUiTypeName: String, val label: String) {
    LOCATION("blocked_location", "TYPE_LOCATION", "Location"),
    CAMERA("blocked_camera", "TYPE_CAMERA", "Camera"),
    MICROPHONE("blocked_microphone", "TYPE_MICROPHONE", "Microphone"),
}

object PrefsContract {
    const val PREFS_NAME = "dotfilter_prefs"
    const val LOCAL_PREFS_NAME = "dotfilter_local_prefs"
    const val KEY_ENABLED = "module_enabled"
    const val KEY_BLOCKED_LOCATION = "blocked_location"
    const val KEY_BLOCKED_CAMERA = "blocked_camera"
    const val KEY_BLOCKED_MICROPHONE = "blocked_microphone"
    const val TARGET_SYSTEMUI_PACKAGE = "com.android.systemui"
}
