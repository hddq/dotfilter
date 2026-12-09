package org.hddq.dotfilter.debug

import org.hddq.dotfilter.data.BlacklistSnapshot
import org.hddq.dotfilter.ui.FrameworkStatus
import org.hddq.dotfilter.ui.InstalledAppItem

object DemoDataProvider {
    const val isSupported: Boolean = false
    const val EXTRA_DEMO_MODE = "demo_mode"
    const val EXTRA_DEMO_SHEET_PACKAGE = "demo_sheet_package"

    val apps: List<InstalledAppItem> = emptyList()
    val initialBlacklist = BlacklistSnapshot()
    val frameworkStatus: FrameworkStatus = FrameworkStatus.Disconnected
}
