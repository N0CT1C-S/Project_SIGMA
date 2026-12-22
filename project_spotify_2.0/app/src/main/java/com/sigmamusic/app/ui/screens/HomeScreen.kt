package com.sigmamusic.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.ui.components.MiniPlayerBar
import com.sigmamusic.app.ui.components.TrackRowItem
import com.sigmamusic.app.ui.viewmodel.MainMusicViewModel

@Composable
fun HomeScreen(
    viewModel: MainMusicViewModel,
    onOpenFullPlayer: (TrackDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val activeTrack = uiState.currentTrack

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (activeTrack != null) {
                MiniPlayerBar(
                    track = activeTrack,
                    isPlaying = isPlaying,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onClick = { onOpenFullPlayer(activeTrack) }
                )
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading && uiState.tracks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.errorMessage != null && uiState.tracks.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Button(onClick = viewModel::loadTracks) {
                        Text("Coba Muat Ulang")
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "header") {
                        Text(
                            text = "Σ-Music",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    items(
                        items = uiState.tracks,
                        key = { it.id }
                    ) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = track.id == activeTrack?.id,
                            onClick = { viewModel.selectAndPlay(track) }
                        )
                    }
                }
            }
        }
    }
}
