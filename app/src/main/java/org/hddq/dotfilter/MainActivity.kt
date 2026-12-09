package org.hddq.dotfilter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import org.hddq.dotfilter.ui.DotFilterScreen
import org.hddq.dotfilter.ui.DotFilterViewModel
import org.hddq.dotfilter.ui.theme.DotFilterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        setContent {
            DotFilterTheme {
                val viewModel: DotFilterViewModel = viewModel()
                DotFilterScreen(viewModel = viewModel)
            }
        }
    }
}
