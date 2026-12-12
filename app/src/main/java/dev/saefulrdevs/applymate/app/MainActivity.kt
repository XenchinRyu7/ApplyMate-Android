package dev.saefulrdevs.applymate.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.saefulrdevs.applymate.domain.entities.AppThemeMode
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.ui.RootScreen

class MainActivity : ComponentActivity() {
    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        container = AppContainer(applicationContext)
        setContent {
            val state by container.viewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (state.preferences.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            ApplyMateTheme(darkTheme = isDark) {
                RootScreen(viewModel = container.viewModel)
            }
        }
    }
}
