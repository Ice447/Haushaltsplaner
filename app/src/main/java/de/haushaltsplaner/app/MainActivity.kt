package de.haushaltsplaner.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import de.haushaltsplaner.app.ui.HaushaltsplanerNavHost
import de.haushaltsplaner.app.ui.MainViewModel
import de.haushaltsplaner.app.ui.theme.HaushaltsplanerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as HaushaltsplanerApp).container.repository
        setContent {
            HaushaltsplanerTheme {
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(repository)
                )
                HaushaltsplanerNavHost(viewModel = mainViewModel)
            }
        }
    }
}
