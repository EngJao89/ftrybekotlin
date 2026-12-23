package br.com.ftrybe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.presentation.antifraud.AntifraudConsentRoute
import br.com.ftrybe.presentation.main.MainRoute
import br.com.ftrybe.presentation.security.DeviceIntegrityWarningRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FTrybeTheme {
                MainRoute(modifier = Modifier.fillMaxSize())
                AntifraudConsentRoute()
                DeviceIntegrityWarningRoute()
            }
        }
    }
}
