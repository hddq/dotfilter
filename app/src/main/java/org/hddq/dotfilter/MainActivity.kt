package org.hddq.dotfilter

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import org.hddq.dotfilter.debug.DemoDataProvider
import org.hddq.dotfilter.ui.DotFilterScreen
import org.hddq.dotfilter.ui.DotFilterViewModel
import org.hddq.dotfilter.ui.theme.DotFilterTheme

class MainActivity : ComponentActivity() {

    private var startInDemoMode by mutableStateOf(false)
    private var demoSheetPackage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        applyDemoIntent(intent)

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyDemoIntent(intent)
    }

    private fun applyDemoIntent(intent: Intent?) {
        if (!DemoDataProvider.isSupported || intent == null) return
        val demo = intent.getBooleanExtra(DemoDataProvider.EXTRA_DEMO_MODE, false)
        startInDemoMode = demo
        demoSheetPackage = if (demo) {
            intent.getStringExtra(DemoDataProvider.EXTRA_DEMO_SHEET_PACKAGE)
        } else {
            null
        }
    }
}
