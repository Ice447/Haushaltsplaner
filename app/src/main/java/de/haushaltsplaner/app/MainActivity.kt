package de.haushaltsplaner.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.haushaltsplaner.app.data.model.ThemeMode
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.ui.HaushaltsplanerNavHost
import de.haushaltsplaner.app.ui.MainViewModel
import de.haushaltsplaner.app.ui.theme.HaushaltsplanerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HaushaltsplanerApp).container
        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(container.repository, container.preferencesStore)
            )
            val userPreferences by mainViewModel.userPreferences.collectAsStateWithLifecycle()
            MoneyFormatter.activeCurrency = userPreferences.currency
            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (userPreferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDarkTheme) {
                val style = if (isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            HaushaltsplanerTheme(
                darkTheme = isDarkTheme,
                dynamicColor = userPreferences.dynamicColor,
                colorPalette = userPreferences.colorPalette,
                amoledDark = userPreferences.amoledDark,
                currency = userPreferences.currency
            ) {
                HaushaltsplanerNavHost(viewModel = mainViewModel)
            }
        }
    }
}
