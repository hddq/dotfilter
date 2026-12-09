package org.hddq.dotfilter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.hddq.dotfilter.ui.DotFilterScreen
import org.hddq.dotfilter.ui.theme.DotFilterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DotFilterTheme {
                DotFilterScreen()
            }
        }
    }
}
