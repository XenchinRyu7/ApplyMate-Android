package dev.saefulrdevs.applymate.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.ui.RootScreen

class MainActivity : ComponentActivity() {
    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = AppContainer(applicationContext)
        setContent {
            ApplyMateTheme {
                RootScreen(viewModel = container.viewModel)
            }
        }
    }
}
