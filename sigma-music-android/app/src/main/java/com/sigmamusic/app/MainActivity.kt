package com.sigmamusic.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sigmamusic.app.ui.screens.HomeScreen
import com.sigmamusic.app.ui.viewmodel.MainMusicViewModel

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully by system notification visibility */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as SigmaMusicApp
        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainMusicViewModel(
                    appContext = applicationContext,
                    playerManager = app.playerManager
                ) as T
            }
        }

        setContent {
            val viewModel: MainMusicViewModel = viewModel(factory = viewModelFactory)

            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF0C0C0F),
                    surface = Color(0xFF0C0C0F),
                    primary = Color.White,
                    onPrimary = Color.Black
                )
            ) {
                val pkgVersion = androidx.compose.runtime.remember {
                    packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
                }
                com.sigmamusic.app.ui.components.AutoUpdateDialog(currentVersion = pkgVersion)
                HomeScreen(viewModel = viewModel)
            }
        }
    }
}
