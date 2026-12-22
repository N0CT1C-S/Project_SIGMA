package com.sigmamusic.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sigmamusic.app.data.remote.FlaskApiService
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.player.MusicPlayerManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MusicUiState(
    val tracks: List<TrackDto> = emptyList(),
    val queue: List<TrackDto> = emptyList(),
    val currentTrack: TrackDto? = null,
    val selectedMood: String = "all",
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lyrics: String = "",
    val isLoadingLyrics: Boolean = false
)

class MainMusicViewModel(
    private val apiService: FlaskApiService,
    val playerManager: MusicPlayerManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MusicUiState())
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying
    val isBuffering: StateFlow<Boolean> = playerManager.isBuffering

    private var searchJob: Job? = null

    init {
        playerManager.onTrackCompleted = { playNext() }
        loadMood("all")
    }

    fun loadMood(mood: String) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(selectedMood = mood, searchQuery = "", isLoading = true, errorMessage = null)
        }
        viewModelScope.launch {
            try {
                val res = apiService.getHome(mood)
                val list = (res.mix + res.trending).distinctBy { it.id }
                _uiState.update { it.copy(tracks = list, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Gagal terhubung ke Flask"
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.isBlank()) {
            loadMood(_uiState.value.selectedMood)
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val raw = apiService.searchRaw(query.trim())
                val results = NetworkModule.parseTracksFlexible(raw)
                _uiState.update { it.copy(tracks = results, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Pencarian gagal"
                    )
                }
            }
        }
    }

    fun selectAndPlay(track: TrackDto) {
        val currentList = _uiState.value.tracks.ifEmpty { listOf(track) }
        _uiState.update {
            it.copy(
                currentTrack = track,
                queue = currentList,
                lyrics = "",
                isLoadingLyrics = true
            )
        }
        playerManager.playTrack(track)
        fetchLyricsFor(track)
    }

    private fun fetchLyricsFor(track: TrackDto) {
        viewModelScope.launch {
            try {
                val raw = apiService.getLyricsRaw(track.id, track.title, track.artist)
                val parsed = NetworkModule.parseLyricsFlexible(raw)
                _uiState.update { it.copy(lyrics = parsed, isLoadingLyrics = false) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        lyrics = "Lirik tidak tersedia atau endpoint /api/lyrics belum aktif.",
                        isLoadingLyrics = false
                    )
                }
            }
        }
    }

    fun playNext() {
        val state = _uiState.value
        val q = state.queue
        val cur = state.currentTrack ?: return
        if (q.isEmpty()) return
        val idx = q.indexOfFirst { it.id == cur.id }
        val nextTrack = if (idx >= 0 && idx + 1 < q.size) q[idx + 1] else q.first()
        selectAndPlay(nextTrack)
    }

    fun playPrevious() {
        if (playerManager.currentPositionMs() > 4000L) {
            playerManager.seekTo(0L)
            return
        }
        val state = _uiState.value
        val q = state.queue
        val cur = state.currentTrack ?: return
        if (q.isEmpty()) return
        val idx = q.indexOfFirst { it.id == cur.id }
        val prevTrack = if (idx > 0) q[idx - 1] else q.last()
        selectAndPlay(prevTrack)
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun seekTo(ms: Long) = playerManager.seekTo(ms)
}
