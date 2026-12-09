package org.hddq.dotfilter.debug

import org.hddq.dotfilter.data.BlacklistSnapshot
import org.hddq.dotfilter.ui.FrameworkStatus
import org.hddq.dotfilter.ui.InstalledAppItem

object DemoDataProvider {
    const val isSupported: Boolean = true
    const val EXTRA_DEMO_MODE = "demo_mode"
    const val EXTRA_DEMO_SHEET_PACKAGE = "demo_sheet_package"

    val apps: List<InstalledAppItem> = listOf(
        InstalledAppItem(
            packageName = "com.chiller3.basicsync",
            label = "BasicSync",
            isSystemApp = false,
            requestsLocation = true,
            requestsCamera = false,
            requestsMicrophone = false,
        ),
        InstalledAppItem(
            packageName = "org.breezyweather",
            label = "Breezy Weather",
            isSystemApp = false,
            requestsLocation = true,
            requestsCamera = false,
            requestsMicrophone = false,
        ),
        InstalledAppItem(
            packageName = "app.organicmaps",
            label = "Organic Maps",
            isSystemApp = false,
            requestsLocation = true,
            requestsCamera = false,
            requestsMicrophone = false,
        ),
        InstalledAppItem(
            packageName = "org.fdroid.basic",
            label = "F-Droid Basic",
            isSystemApp = false,
            requestsLocation = false,
            requestsCamera = false,
            requestsMicrophone = false,
        ),
        InstalledAppItem(
            packageName = "app.alextran.immich",
            label = "Immich",
            isSystemApp = false,
            requestsLocation = false,
            requestsCamera = false,
            requestsMicrophone = false,
        ),
        InstalledAppItem(
            packageName = "io.github.hddq.restoid",
            label = "Restoid",
            isSystemApp = false,
            requestsLocation = false,
            requestsCamera = false,
            requestsMicrophone = false,
        ),
        InstalledAppItem(
            packageName = "org.fossify.voicerecorder",
            label = "Voice Recorder",
            isSystemApp = false,
            requestsLocation = false,
            requestsCamera = false,
            requestsMicrophone = true,
        ),
    )

    val initialBlacklist = BlacklistSnapshot(
        enabled = true,
        blockedLocation = setOf(
            "com.chiller3.basicsync",
            "org.breezyweather",
        ),
        blockedCamera = emptySet(),
        blockedMicrophone = setOf(
            "org.fossify.voicerecorder",
        ),
    )

    val frameworkStatus = FrameworkStatus.Connected(
        frameworkName = "Vector",
        frameworkVersion = "2.2",
        apiVersion = 102,
        isSystemUiInScope = true,
        isSystemUiHooked = true,
    )
}
