package org.hddq.dotfilter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import org.hddq.dotfilter.debug.DemoDataProvider
import org.hddq.dotfilter.ui.DotFilterScreen
import org.hddq.dotfilter.ui.DotFilterViewModel
import org.hddq.dotfilter.ui.theme.DotFilterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        val startInDemoMode = DemoDataProvider.isSupported &&
            intent.getBooleanExtra(DemoDataProvider.EXTRA_DEMO_MODE, false)
        val demoSheetPackage = if (startInDemoMode) {
            intent.getStringExtra(DemoDataProvider.EXTRA_DEMO_SHEET_PACKAGE)
        } else {
            null
        }

        setContent {
            DotFilterTheme {
                val viewModel: DotFilterViewModel = viewModel()
                LaunchedEffect(startInDemoMode) {
                    if (startInDemoMode) {
                        viewModel.setDemoMode(true)
                    }
                }
                DotFilterScreen(
                    viewModel = viewModel,
                    initialDemoSheetPackage = demoSheetPackage,
                )
            }
        }
    }
}
