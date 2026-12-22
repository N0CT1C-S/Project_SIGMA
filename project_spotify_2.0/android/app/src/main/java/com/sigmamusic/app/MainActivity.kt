package com.sigmamusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.remember
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.ui.screens.HomeScreen
import com.sigmamusic.app.ui.viewmodel.MainMusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val playerManager = (application as SigmaMusicApp).playerManager

        setContent {
            val apiService = remember { NetworkModule.createApiService() }
            val viewModel = remember {
                MainMusicViewModel(apiService = apiService, playerManager = playerManager)
            }

            MaterialTheme(colorScheme = darkColorScheme()) {
                HomeScreen(viewModel = viewModel)
            }
        }
    }
}
