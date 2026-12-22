package com.sigmamusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.remember
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.player.MusicPlayerManager
import com.sigmamusic.app.ui.screens.HomeScreen
import com.sigmamusic.app.ui.viewmodel.MainMusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val apiService = remember {
                NetworkModule.createApiService("https://ganti-dengan-url-flask-kamu.trycloudflare.com/")
            }
            val playerManager = remember {
                MusicPlayerManager(applicationContext)
            }
            val viewModel = remember {
                MainMusicViewModel(apiService = apiService, playerManager = playerManager)
            }

            MaterialTheme(colorScheme = darkColorScheme()) {
                    val pkgVersion = remember {
                        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
                    }
                    com.sigmamusic.app.ui.components.AutoUpdateDialog(currentVersion = pkgVersion)

                    HomeScreen(
                        viewModel = viewModel,
                        onOpenFullPlayer = { /* Nanti kita sambungkan ke layar pemutar penuh */ }
                    )
                }
        }
    }
}
