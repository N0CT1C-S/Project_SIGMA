package com.sigmamusic.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sigmamusic.app.data.remote.FlaskApiService
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.player.MusicPlayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MusicUiState(
    val tracks: List<TrackDto> = emptyList(),
    val currentTrack: TrackDto? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MainMusicViewModel(
    private val apiService: FlaskApiService,
    val playerManager: MusicPlayerManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MusicUiState())
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying

    init {
        loadTracks()
    }

    fun loadTracks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val result = apiService.getHomeTracks()
                _uiState.update { it.copy(tracks = result, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Gagal memuat lagu dari Flask"
                    )
                }
            }
        }
    }

    fun selectAndPlay(track: TrackDto) {
        _uiState.update { it.copy(currentTrack = track) }
        playerManager.playTrack(track.streamUrl)
    }

    fun togglePlayPause() {
        playerManager.togglePlayPause()
    }

    override fun onCleared() {
        playerManager.release()
        super.onCleared()
    }
}
