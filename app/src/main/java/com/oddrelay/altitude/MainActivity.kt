package com.oddrelay.altitude

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.oddrelay.altitude.ui.AltitudeApp
import com.oddrelay.altitude.ui.theme.AltitudeTheme

/**
 * Main activity for the Altitude application.
 * Sets up edge-to-edge display and hosts the root Compose UI hierarchy.
 */
class MainActivity : ComponentActivity() {
    /**
     * Called when the activity is starting. Configures edge-to-edge appearance
     * and sets the Jetpack Compose content view.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            AltitudeTheme {
                AltitudeApp()
            }
        }
    }
}

