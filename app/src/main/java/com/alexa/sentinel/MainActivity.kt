package com.alexa.sentinel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alexa.sentinel.core.theme.SentinelTheme
import com.alexa.sentinel.ui.SentinelApp
import com.alexa.sentinel.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as SentinelApplication).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(container))
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()

            SentinelTheme(themeMode = themeMode) {
                SentinelApp(
                    container = container,
                    mainViewModel = mainViewModel
                )
            }
        }
    }
}
