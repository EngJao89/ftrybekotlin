package br.com.ftrybe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import br.com.ftrybe.presentation.main.MainRoute
import br.com.ftrybe.ui.theme.FtrybekotlinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FtrybekotlinTheme {
                MainRoute(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
