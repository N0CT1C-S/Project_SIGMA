package com.sigmamusic.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sigmamusic.app.data.remote.FlaskApiService
import com.sigmamusic.app.data.remote.NetworkModule
import com.sigmamusic.app.data.remote.dto.ArtistDetail
import com.sigmamusic.app.data.remote.dto.LeaderboardEntry
import com.sigmamusic.app.data.remote.dto.LyricLine
import com.sigmamusic.app.data.remote.dto.PlaylistSummary
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.data.remote.dto.UserProfile
import com.sigmamusic.app.data.remote.dto.WrappedSummary
import com.sigmamusic.app.player.MusicPlayerManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class MusicUiState(
    val isInitialSplash: Boolean = true,
    val activeTab: String = "home",
    val user: UserProfile = UserProfile(),
    val mixTracks: List<TrackDto> = emptyList(),
    val trendingTracks: List<TrackDto> = emptyList(),
    val searchResults: List<TrackDto> = emptyList(),
    val likedTracks: List<TrackDto> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val openedPlaylist: PlaylistSummary? = null,
    val openedPlaylistTracks: List<TrackDto> = emptyList(),
    val historyTracks: List<TrackDto> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val wrappedPeriod: String = "weekly",
    val wrappedSummary: WrappedSummary = WrappedSummary(),
    val queue: List<TrackDto> = emptyList(),
    val currentTrack: TrackDto? = null,
    val currentMvVideoId: String? = null,
    val selectedMood: String = "all",
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val toastMessage: String? = null,
    val lyricLines: List<LyricLine> = emptyList(),
    val isLoadingLyrics: Boolean = false,
    val isTranslatingLyrics: Boolean = false,
    val showTranslatedLyrics: Boolean = false,
    val shuffleOn: Boolean = false,
    val repeatMode: Int = 0,
    val sleepMinutes: Int = 0,
    val serverUrl: String = NetworkModule.currentBaseUrl,
    val selectedArtist: ArtistDetail? = null,
    val isLoadingArtist: Boolean = false
)

class MainMusicViewModel(
    private val appContext: Context,
    val playerManager: MusicPlayerManager
) : ViewModel() {

    private var apiService: FlaskApiService = NetworkModule.createApiService()

    private val _uiState = MutableStateFlow(
        MusicUiState(user = UserProfile(username = NetworkModule.getSavedUsername(appContext)))
    )
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying
    val isBuffering: StateFlow<Boolean> = playerManager.isBuffering
    val playerError: StateFlow<String?> = playerManager.playerError

    private var genreFetchJob: kotlinx.coroutines.Job? = null
    private val moodMixCache = mutableMapOf<String, List<TrackDto>>()
    private val moodTrendingCache = mutableMapOf<String, List<TrackDto>>()
    private val prewarmedIds = mutableSetOf<String>()
    private var searchJob: Job? = null
    private var sleepJob: Job? = null
    private var listenJob: Job? = null

    init {
        playerManager.onTrackCompleted = {
            if (_uiState.value.repeatMode == 2) {
                playerManager.seekTo(0L)
                playerManager.play()
            } else {
                playNext()
            }
        }
        syncUserSession(_uiState.value.user.username)
        loadMood("all")

        // isInitialSplash ditutup oleh HomeScreen setelah animasi selesai
    }

    fun finishSplash() {
        _uiState.update { it.copy(isInitialSplash = false) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }


    fun uploadProfileMedia(uri: Uri, type: String) {
        val username = _uiState.value.user.username.ifBlank { return }
        viewModelScope.launch {
            try {
                val contentResolver = appContext.contentResolver
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: run {
                        showToast("Gagal membaca file media")
                        return@launch
                    }
                val rawMime = (contentResolver.getType(uri) ?: "").lowercase()
                val isMp4Magic = bytes.size > 8 &&
                    bytes[4] == 'f'.code.toByte() &&
                    bytes[5] == 't'.code.toByte() &&
                    bytes[6] == 'y'.code.toByte() &&
                    bytes[7] == 'p'.code.toByte()
                val isWebmMagic = bytes.size > 4 &&
                    bytes[0] == 0x1A.toByte() &&
                    bytes[1] == 0x45.toByte() &&
                    bytes[2] == 0xDF.toByte() &&
                    bytes[3] == 0xA3.toByte()
                val isPngMagic = bytes.size > 4 &&
                    bytes[0] == 0x89.toByte() &&
                    bytes[1] == 'P'.code.toByte() &&
                    bytes[2] == 'N'.code.toByte() &&
                    bytes[3] == 'G'.code.toByte()
                val ext = when {
                    rawMime.contains("webm") || isWebmMagic -> "webm"
                    rawMime.contains("quicktime") -> "mov"
                    rawMime.contains("mp4") || rawMime.startsWith("video/") || isMp4Magic -> "mp4"
                    rawMime.contains("png") || isPngMagic -> "png"
                    rawMime.contains("webp") -> "webp"
                    else -> "jpg"
                }
                val mime = when (ext) {
                    "mp4" -> "video/mp4"
                    "webm" -> "video/webm"
                    "mov" -> "video/quicktime"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    else -> "image/jpeg"
                }
                val reqUser = username.toRequestBody("text/plain".toMediaTypeOrNull())
                val reqType = type.toRequestBody("text/plain".toMediaTypeOrNull())
                val reqFile = bytes.toRequestBody(mime.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", "${type}.$ext", reqFile)
                val res = apiService.uploadProfileMedia(reqUser, reqType, part)
                val parsed = NetworkModule.parseUserProfile(res, username)
                val rawUrl = (res as? kotlinx.serialization.json.JsonObject)
                    ?.get("url")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                    ?.trim().orEmpty()
                val fullUrl = when {
                    rawUrl.isEmpty() -> ""
                    rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
                    else -> "${NetworkModule.currentBaseUrl.trimEnd('/')}/${rawUrl.trimStart('/')}"
                }
                _uiState.update { state ->
                    val prev = state.user
                    val fixed = if (type == "banner") {
                        parsed.copy(
                            avatarUrl = parsed.avatarUrl.ifBlank { prev.avatarUrl },
                            bannerUrl = fullUrl.ifBlank { parsed.bannerUrl.ifBlank { prev.bannerUrl } }
                        )
                    } else {
                        parsed.copy(
                            avatarUrl = fullUrl.ifBlank { parsed.avatarUrl.ifBlank { prev.avatarUrl } },
                            bannerUrl = parsed.bannerUrl.ifBlank { prev.bannerUrl }
                        )
                    }
                    NetworkModule.saveUserProfile(
                        appContext,
                        fixed.username,
                        fixed.avatarUrl,
                        fixed.bannerUrl,
                        fixed.level,
                        fixed.xp,
                        fixed.streak
                    )
                    state.copy(user = fixed)
                }
                showToast(if (type == "banner") "Banner diperbarui!" else "Foto profil diperbarui!")
            } catch (e: Exception) {
                showToast(e.localizedMessage ?: "Gagal mengunggah gambar")
            }
        }
    }

    fun selectTab(tab: String) {
        _uiState.update { it.copy(activeTab = tab, openedPlaylist = null) }
        val username = _uiState.value.user.username
        when (tab) {
            "likes" -> fetchLikes(username)
            "playlists" -> fetchPlaylists(username)
            "you" -> {
                fetchWrapped(username, _uiState.value.wrappedPeriod)
                fetchHistory(username)
            }
            "history" -> fetchHistory(username)
            "wrapped" -> {
                fetchWrapped(username, _uiState.value.wrappedPeriod)
                fetchLeaderboard()
            }
        }
    }

    fun updateServerUrl(newUrl: String) {
        val updated = NetworkModule.updateBaseUrl(appContext, newUrl)
        apiService = NetworkModule.createApiService(updated)
        _uiState.update { it.copy(serverUrl = updated, errorMessage = null) }
        playerManager.clearError()
        syncUserSession(_uiState.value.user.username)
        loadMood(_uiState.value.selectedMood)
    }

    fun loginWithUsername(usernameInput: String) {
        showToast("Login hanya dengan username sudah dinonaktifkan. Gunakan Email & Password.")
    }

    fun authWithGoogle(emailOrUsername: String, displayName: String = "") {
        val rawInput = emailOrUsername.trim()
        val inferredUsername = displayName.trim().ifBlank {
            if (rawInput.contains("@")) rawInput.substringBefore("@") else rawInput
        }.ifBlank { "Sigma" }
        val inferredEmail = if (rawInput.contains("@")) rawInput else "${inferredUsername.lowercase()}@gmail.com"

        viewModelScope.launch {
            try {
                val payload = buildJsonObject {
                    put("provider", "google")
                    put("username", inferredUsername)
                    put("name", displayName.trim().ifBlank { inferredUsername })
                    put("email", inferredEmail)
                }
                val res = runCatching { apiService.authGoogle(payload) }.getOrElse {
                    apiService.authEmail(
                        buildJsonObject {
                            put("mode", "login")
                            put("provider", "google")
                            put("username", inferredUsername)
                            put("email", inferredEmail)
                        }
                    )
                }
                val profile = NetworkModule.parseUserProfile(res, inferredUsername)
                NetworkModule.saveUserProfile(
                    appContext,
                    profile.username,
                    profile.avatarUrl,
                    profile.bannerUrl,
                    profile.level,
                    profile.xp,
                    profile.streak
                )
                _uiState.update { it.copy(user = profile) }
                syncUserSession(profile.username)
                showToast("Masuk dengan Google sebagai ${profile.username}")
            } catch (e: Exception) {
                showToast(e.localizedMessage ?: "Login Google gagal")
            }
        }
    }

    fun authWithEmail(isRegister: Boolean, username: String, email: String, password: String) {
        viewModelScope.launch {
            try {
                val payload = buildJsonObject {
                    put("mode", if (isRegister) "register" else "login")
                    put("username", username.trim())
                    put("email", email.trim())
                    put("password", password)
                }
                val res = apiService.authEmail(payload)
                val obj = runCatching { res.jsonObject }.getOrNull()
                val needsOtp = obj?.get("requires_otp")?.jsonPrimitive?.content == "true"
                if (needsOtp) {
                    showToast("Kode OTP telah dikirim ke ${email.trim()}")
                    return@launch
                }
                val profile = NetworkModule.parseUserProfile(res, username.ifBlank { email.substringBefore("@") })
                NetworkModule.saveUsername(appContext, profile.username)
                _uiState.update { it.copy(user = profile) }
                syncUserSession(profile.username)
                showToast("Berhasil masuk sebagai ${profile.username}")
            } catch (e: Exception) {
                showToast(e.localizedMessage ?: "Autentikasi gagal")
            }
        }
    }


    fun verifyOtp(email: String, otp: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val payload = buildJsonObject {
                    put("email", email.trim())
                    put("otp", otp.trim())
                }
                val res = apiService.verifyOtp(payload)
                val profile = NetworkModule.parseUserProfile(res, email.substringBefore("@"))
                NetworkModule.saveUsername(appContext, profile.username)
                _uiState.update { it.copy(user = profile) }
                syncUserSession(profile.username)
                showToast("Verifikasi berhasil! Selamat datang ${profile.username}")
                onSuccess()
            } catch (e: Exception) {
                showToast(e.localizedMessage ?: "Kode OTP salah atau kedaluwarsa")
            }
        }
    }

    private fun syncUserSession(username: String) {
        val savedAvatar = NetworkModule.getSavedProfileAvatar(appContext)
        val savedBanner = NetworkModule.getSavedProfileBanner(appContext)
        val savedLevel = NetworkModule.getSavedProfileLevel(appContext)
        val savedXp = NetworkModule.getSavedProfileXp(appContext)
        val savedStreak = NetworkModule.getSavedProfileStreak(appContext)
        _uiState.update { state ->
            val u = state.user
            state.copy(
                user = u.copy(
                    username = u.username.ifBlank { username },
                    avatarUrl = u.avatarUrl.ifBlank { savedAvatar },
                    bannerUrl = u.bannerUrl.ifBlank { savedBanner },
                    level = if (u.level <= 1 && savedLevel > 1) savedLevel else u.level,
                    xp = if (u.xp == 0 && savedXp > 0) savedXp else u.xp,
                    streak = if (u.streak == 0 && savedStreak > 0) savedStreak else u.streak
                )
            )
        }
        viewModelScope.launch {
            fetchWrapped(username, _uiState.value.wrappedPeriod)
            fetchLikes(username)
            fetchPlaylists(username)
        }
    }

    fun loadMood(mood: String) {
        searchJob?.cancel()
        genreFetchJob?.cancel()
        val cachedMix = moodMixCache[mood]
        val cachedTrending = moodTrendingCache[mood]
        if (cachedMix != null && cachedTrending != null) {
            _uiState.update {
                it.copy(
                    selectedMood = mood,
                    searchQuery = "",
                    mixTracks = cachedMix,
                    trendingTracks = cachedTrending,
                    isLoading = false,
                    errorMessage = null
                )
            }
            return
        }
        _uiState.update {
            it.copy(selectedMood = mood, searchQuery = "", isLoading = true, errorMessage = null)
        }
        genreFetchJob = viewModelScope.launch {
            try {
                val res = apiService.getHome(mood)
                moodMixCache[mood] = res.mix
                moodTrendingCache[mood] = res.trending
                _uiState.update {
                    it.copy(
                        mixTracks = res.mix,
                        trendingTracks = res.trending,
                        isLoading = false,
                    )
                }
                prewarmTracks(res.mix.take(3).map { it.id })
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                            errorMessage = "Tidak bisa terhubung ke ${NetworkModule.currentBaseUrl} (${e.localizedMessage ?: "Timeout"})"
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchResults = if (query.isBlank()) emptyList() else it.searchResults,
                errorMessage = if (query.isBlank()) null else it.errorMessage,
                isLoading = if (query.isBlank()) false else it.isLoading
            )
        }
    }

    fun submitSearch(rawQuery: String = _uiState.value.searchQuery) {
        val clean = rawQuery.trim()
        searchJob?.cancel()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), isLoading = false) }
            return
        }
        _uiState.update { it.copy(searchQuery = clean, isLoading = true, errorMessage = null) }
        searchJob = viewModelScope.launch {
            try {
                val raw = apiService.searchRaw(clean)
                val results = NetworkModule.parseTracksFlexible(raw)
                _uiState.update { it.copy(searchResults = results, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Pencarian gagal")
                }
            }
        }
    }

    fun shuffleAndPlayAll() {
        val state = _uiState.value
        val combined = (state.mixTracks + state.trendingTracks).distinctBy { it.id }
        if (combined.isEmpty()) return
        val shuffled = combined.shuffled()
        _uiState.update { it.copy(shuffleOn = true) }
        selectAndPlay(shuffled.first(), shuffled)
    }

    fun selectAndPlay(track: TrackDto, customQueue: List<TrackDto>? = null) {
        val state = _uiState.value
        val activeQueue = (customQueue
            ?: if (state.searchQuery.isNotBlank()) state.searchResults
            else (state.mixTracks + state.trendingTracks).distinctBy { it.id }.ifEmpty { listOf(track) })
            .distinctBy { it.id }

        _uiState.update {
            it.copy(
                currentTrack = track,
                currentMvVideoId = track.id,
                queue = activeQueue,
                lyricLines = emptyList(),
                isLoadingLyrics = true,
                showTranslatedLyrics = false
            )
        }
        playerManager.playTrack(track)
        fetchLyricsFor(track)
        fetchMvCanvasFor(track)
        scheduleListenRecord(track)
    }

    private fun fetchMvCanvasFor(track: TrackDto) {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getTrackCanvas(track.title, track.artist, track.id)
                val mvId = NetworkModule.parseMvVideoId(res, track.id)
                if (_uiState.value.currentTrack?.id == track.id) {
                    _uiState.update { it.copy(currentMvVideoId = mvId) }
                }
            }
        }
    }

    private fun scheduleListenRecord(track: TrackDto) {
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            delay(6_000L)
            runCatching {
                val username = _uiState.value.user.username
                val payload = NetworkModule.trackToJson(track, mapOf("username" to username))
                val res = apiService.recordListen(payload)
                val updatedUser = NetworkModule.parseUserProfile(res, username)
                if (updatedUser.xp > 0 || updatedUser.streak > 0) {
                    _uiState.update { it.copy(user = updatedUser) }
                }
                fetchWrapped(username, _uiState.value.wrappedPeriod)
            }
        }
    }

    private fun needsAutoThreeTier(lines: List<LyricLine>): Boolean {
        val cjkRegex = Regex("[\\u1100-\\u11ff\\u3040-\\u30ff\\u3130-\\u318f\\u3400-\\u4dbf\\u4e00-\\u9fff\\uac00-\\ud7af]")
        val latinWords = setOf(
            "et", "in", "non", "est", "cum", "per", "ad", "ex", "de", "ut", "sed",
            "quae", "qui", "quod", "dominus", "domine", "deus", "dei", "sanctus",
            "gloria", "anima", "vita", "mors", "lacrimosa", "dies", "illa", "irae",
            "requiem", "aeternam", "dona", "eis", "ave", "maria", "gratia", "plena",
            "benedictus", "amen", "kyrie", "eleison", "agnus", "mundi", "miserere",
            "nobis", "pacem", "lux", "luceat", "salve", "regina", "fortuna", "velut"
        )
        return lines.any { line ->
            val t = line.text
            if (cjkRegex.containsMatchIn(t)) return@any true
            val words = t.lowercase().replace(Regex("[^a-z\\s]"), "").split(Regex("\\s+")).toSet()
            words.intersect(latinWords).size >= 2
        }
    }

    private var lyricsJob: kotlinx.coroutines.Job? = null
    private var translateJob: kotlinx.coroutines.Job? = null
    private val lyricsCache = mutableMapOf<String, List<LyricLine>>()

    private fun fetchLyricsFor(track: TrackDto) {
        lyricsJob?.cancel()
        translateJob?.cancel()
        val reqTrackId = track.id
        _uiState.update {
            it.copy(isLoadingLyrics = true, isTranslatingLyrics = false, showTranslatedLyrics = false)
        }
        val cached = lyricsCache[reqTrackId]
        if (!cached.isNullOrEmpty()) {
            _uiState.update {
                it.copy(
                    lyricLines = cached,
                    isLoadingLyrics = false,
                    showTranslatedLyrics = cached.any { l -> !l.translated.isNullOrBlank() }
                )
            }
            return
        }
        lyricsJob = viewModelScope.launch {
            try {
                val raw = apiService.getLyricsRaw(track.id, track.title, track.artist)
                if (_uiState.value.currentTrack?.id != reqTrackId) return@launch
                val lines = NetworkModule.parseLyricsStructured(raw)
                val finalLines = lines.ifEmpty { listOf(LyricLine(text = "Lirik tidak tersedia untuk lagu ini.")) }
                _uiState.update {
                    it.copy(
                        lyricLines = finalLines,
                        isLoadingLyrics = false
                    )
                }
                if (lines.isNotEmpty() && needsAutoThreeTier(lines)) {
                    requestThreeTierLyrics(lines, silentError = true, expectedTrackId = reqTrackId)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                if (_uiState.value.currentTrack?.id != reqTrackId) return@launch
                _uiState.update {
                    val hasValid = it.lyricLines.any { l -> !l.text.startsWith("Lirik tidak tersedia") && l.text.isNotBlank() }
                    it.copy(
                        lyricLines = if (hasValid) it.lyricLines else listOf(LyricLine(text = "Lirik tidak tersedia untuk lagu ini.")),
                        isLoadingLyrics = false
                    )
                }
            }
        }
    }

    fun toggleTranslateLyrics() {
        val state = _uiState.value
        if (state.showTranslatedLyrics) {
            _uiState.update { it.copy(showTranslatedLyrics = false) }
            return
        }
        if (state.lyricLines.any { !it.translated.isNullOrBlank() }) {
            _uiState.update { it.copy(showTranslatedLyrics = true) }
            return
        }
        requestThreeTierLyrics(state.lyricLines, silentError = false)
    }

    private fun isSameLyricNormalized(a: String?, b: String?): Boolean {
        if (a.isNullOrBlank() || b.isNullOrBlank()) return false
        val norm = { s: String ->
            s.lowercase()
                .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
        return norm(a) == norm(b)
    }

    private fun requestThreeTierLyrics(
        sourceLines: List<LyricLine>,
        silentError: Boolean,
        expectedTrackId: String? = _uiState.value.currentTrack?.id,
        retryCount: Int = 1
    ) {
        val validIndices = sourceLines.mapIndexedNotNull { idx, line ->
            if (line.text.isNotBlank() && line.text != "♪" && !line.text.startsWith("Lirik tidak tersedia")) idx else null
        }
        if (validIndices.isEmpty()) return

        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingLyrics = true) }
            try {
                val linesToSend = validIndices.map { sourceLines[it].text }
                val payload = buildJsonObject {
                    put("target", "id")
                    if (!expectedTrackId.isNullOrBlank()) put("videoId", expectedTrackId)
                    put("lines", JsonArray(linesToSend.map { JsonPrimitive(it) }))
                }
                val res = kotlinx.coroutines.withTimeoutOrNull(5_000L) { apiService.translateLyrics(payload) } ?: throw java.io.IOException("Backend translate timeout")
                if (expectedTrackId != null && _uiState.value.currentTrack?.id != expectedTrackId) return@launch
                val obj = runCatching { res.jsonObject }.getOrNull()
                val translatedList = runCatching { obj?.get("translations")?.jsonArray }.getOrNull()
                    ?.map { runCatching { it.jsonPrimitive.content }.getOrDefault("").let { v -> if (v == "null") "" else v } }
                    ?: NetworkModule.parseTranslations(res)
                val romanizedArray = runCatching {
                    obj?.get("romanizations")?.jsonArray
                        ?: obj?.get("romanization")?.jsonArray
                        ?: obj?.get("romaji")?.jsonArray
                        ?: obj?.get("pinyin")?.jsonArray
                }.getOrNull()
                val romanizedList = romanizedArray
                    ?.map { runCatching { it.jsonPrimitive.content }.getOrDefault("").let { v -> if (v == "null") "" else v } }
                    ?: emptyList()

                val trMap = validIndices.zip(translatedList).toMap()
                val romMap = validIndices.zip(romanizedList).toMap()

                val currentLines = _uiState.value.lyricLines
                if (currentLines.size != sourceLines.size) {
                    _uiState.update { it.copy(isTranslatingLyrics = false) }
                    return@launch
                }
                val merged = currentLines.mapIndexed { idx, line ->
                    val candidateRom = romMap[idx]?.trim()?.takeIf {
                        it.isNotBlank() && !isSameLyricNormalized(it, line.text)
                    }
                    val existingRom = line.romanized?.trim()?.takeIf {
                        it.isNotBlank() && !isSameLyricNormalized(it, line.text)
                    }
                    val finalRom = candidateRom ?: existingRom

                    val candidateTr = trMap[idx]?.trim()?.takeIf {
                        it.isNotBlank() &&
                            !isSameLyricNormalized(it, line.text) &&
                            !isSameLyricNormalized(it, finalRom)
                    }
                    val existingTr = line.translated?.trim()?.takeIf {
                        it.isNotBlank() &&
                            !isSameLyricNormalized(it, line.text) &&
                            !isSameLyricNormalized(it, finalRom)
                    }
                    val finalTr = candidateTr ?: existingTr

                    line.copy(translated = finalTr, romanized = finalRom)
                }
                val missingTrIndices = validIndices.filter { idx -> merged[idx].translated.isNullOrBlank() }
                val finalMerged = if (missingTrIndices.isNotEmpty()) {
                    val fallbackTexts = translateLinesClientSide(missingTrIndices.map { merged[it].text })
                    val fallbackMap = missingTrIndices.zip(fallbackTexts).toMap()
                    merged.mapIndexed { idx, line ->
                        val fb = fallbackMap[idx]?.trim()?.takeIf {
                            it.isNotBlank() &&
                                !isSameLyricNormalized(it, line.text) &&
                                !isSameLyricNormalized(it, line.romanized)
                        }
                        if (line.translated.isNullOrBlank() && fb != null) line.copy(translated = fb) else line
                    }
                } else {
                    merged
                }
                val cjkRx = Regex("[\\u1100-\\u11ff\\u3040-\\u30ff\\u3130-\\u318f\\u3400-\\u4dbf\\u4e00-\\u9fff\\uac00-\\ud7af]")
                val missingRomIndices = validIndices.filter { idx ->
                    finalMerged[idx].romanized.isNullOrBlank() && cjkRx.containsMatchIn(finalMerged[idx].text)
                }
                val finalWithRom = if (missingRomIndices.isNotEmpty()) {
                    val roms = runCatching {
                        romanizeLinesClientSide(missingRomIndices.map { finalMerged[it].text })
                    }.getOrDefault(emptyList())
                    val romMap = missingRomIndices.zip(roms).toMap()
                    finalMerged.mapIndexed { idx, line ->
                        val r = romMap[idx]?.trim()?.takeIf {
                            it.isNotBlank() && !isSameLyricNormalized(it, line.text)
                        }
                        if (line.romanized.isNullOrBlank() && r != null) line.copy(romanized = r) else line
                    }
                } else {
                    finalMerged
                }
                val hasTr = finalWithRom.any { !it.translated.isNullOrBlank() }
                android.util.Log.d("SIGMA_TR", "Track=$expectedTrackId total=${finalWithRom.size} hasTr=$hasTr missing=${missingTrIndices.size} sample=${finalWithRom.firstOrNull { !it.translated.isNullOrBlank() }?.translated?.take(30)}")
                if (expectedTrackId != null && hasTr) {
                    lyricsCache[expectedTrackId] = finalWithRom
                }
                _uiState.update {
                    it.copy(
                        lyricLines = finalWithRom,
                        showTranslatedLyrics = hasTr,
                        isTranslatingLyrics = false
                    )
                }
                if (!hasTr && !silentError) {
                    showToast("Terjemahan belum tersedia, coba tekan lagi")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Backend gagal -> langsung fallback paralel di HP agar terjemahan tetap muncul
                val fallbackTexts = runCatching {
                    translateLinesClientSide(validIndices.map { sourceLines[it].text })
                }.getOrDefault(emptyList())
                if (fallbackTexts.isNotEmpty()) {
                    val fbMap = validIndices.zip(fallbackTexts).toMap()
                    val mergedFb = sourceLines.mapIndexed { idx, line ->
                        val rawFb = fbMap[idx]?.trim().orEmpty()
                        val fb = rawFb.takeIf {
                            it.isNotBlank() && !it.equals(line.text.trim(), ignoreCase = true)
                        }
                        if (fb != null) line.copy(translated = fb) else line
                    }
                    val cjkRx = Regex("[\\u1100-\\u11ff\\u3040-\\u30ff\\u3130-\\u318f\\u3400-\\u4dbf\\u4e00-\\u9fff\\uac00-\\ud7af]")
                    val cjkIndices = validIndices.filter { idx ->
                        mergedFb[idx].romanized.isNullOrBlank() && cjkRx.containsMatchIn(mergedFb[idx].text)
                    }
                    val finalFb = if (cjkIndices.isNotEmpty()) {
                        val roms = runCatching {
                            romanizeLinesClientSide(cjkIndices.map { mergedFb[it].text })
                        }.getOrDefault(emptyList())
                        val romMap = cjkIndices.zip(roms).toMap()
                        mergedFb.mapIndexed { idx, line ->
                            val r = romMap[idx]?.trim()?.takeIf {
                                it.isNotBlank() && !isSameLyricNormalized(it, line.text)
                            }
                            if (line.romanized.isNullOrBlank() && r != null) line.copy(romanized = r) else line
                        }
                    } else {
                        mergedFb
                    }
                    val hasTr = finalFb.any { !it.translated.isNullOrBlank() }
                    if (expectedTrackId != null && hasTr) lyricsCache[expectedTrackId] = finalFb
                    if (expectedTrackId == null || _uiState.value.currentTrack?.id == expectedTrackId) {
                        _uiState.update {
                            it.copy(
                                lyricLines = finalFb,
                                showTranslatedLyrics = hasTr,
                                isTranslatingLyrics = false
                            )
                        }
                    }
                    if (hasTr) return@launch
                }
                if (retryCount > 0 && silentError &&
                    (expectedTrackId == null || _uiState.value.currentTrack?.id == expectedTrackId)
                ) {
                    delay(800L)
                    requestThreeTierLyrics(sourceLines, silentError = true, expectedTrackId = expectedTrackId, retryCount = retryCount - 1)
                    return@launch
                }
                _uiState.update { it.copy(isTranslatingLyrics = false) }
                if (!silentError) showToast("Gagal menerjemahkan lirik")
            }
        }
    }

    private suspend fun fetchRomanizationGtx(line: String): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val clean = line.trim()
            if (clean.isEmpty() || clean == "♪") return@withContext ""
            try {
                val encoded = java.net.URLEncoder.encode(clean, "UTF-8")
                val url = java.net.URL(
                    "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=id&dt=rm&q=$encoded"
                )
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val arr = org.json.JSONArray(body)
                val sentences = arr.optJSONArray(0) ?: return@withContext ""
                val sb = StringBuilder()
                for (i in 0 until sentences.length()) {
                    val item = sentences.optJSONArray(i) ?: continue
                    val rm = item.optString(3, "")
                    if (rm.isNotBlank() && rm != "null") sb.append(rm)
                }
                sb.toString().trim()
            } catch (e: Exception) {
                android.util.Log.e("SIGMA_TR", "Romanize error: ${e.message}")
                ""
            }
        }

    private suspend fun romanizeLinesClientSide(lines: List<String>): List<String> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (lines.isEmpty()) return@withContext emptyList()
            val sem = kotlinx.coroutines.sync.Semaphore(4)
            kotlinx.coroutines.coroutineScope {
                lines.map { line ->
                    async {
                        sem.acquire()
                        try {
                            fetchRomanizationGtx(line)
                        } finally {
                            sem.release()
                        }
                    }
                }.map { it.await() }
            }
        }

    private suspend fun translateSingleLineGtx(line: String): String {
        val clean = line.trim()
        if (clean.isEmpty() || clean == "♪") return ""
        return try {
            val encoded = java.net.URLEncoder.encode(clean, "UTF-8")
            val url = java.net.URL(
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=id&dt=t&q=$encoded"
            )
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = org.json.JSONArray(body)
            val sentences = arr.optJSONArray(0) ?: return ""
            val sb = StringBuilder()
            for (i in 0 until sentences.length()) {
                sb.append(sentences.optJSONArray(i)?.optString(0) ?: "")
            }
            sb.toString().trim()
        } catch (e: Exception) {
            android.util.Log.e("SIGMA_TR", "Single translate error: ${e.message}")
            ""
        }
    }

    private suspend fun translateLinesClientSide(lines: List<String>): List<String> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (lines.isEmpty()) return@withContext emptyList()
            val sem = kotlinx.coroutines.sync.Semaphore(4)
            kotlinx.coroutines.coroutineScope {
                val chunks = lines.chunked(20)
                val deferreds = chunks.map { chunk ->
                    async {
                        try {
                            val cleanChunk = chunk.map { it.replace("\n", " ").trim() }
                            val joined = cleanChunk.joinToString("\n")
                            val encoded = java.net.URLEncoder.encode(joined, "UTF-8")
                            val url = java.net.URL(
                                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=id&dt=t&q=$encoded"
                            )
                            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                                connectTimeout = 6000
                                readTimeout = 6000
                                setRequestProperty("User-Agent", "Mozilla/5.0")
                            }
                            val body = conn.inputStream.bufferedReader().use { it.readText() }
                            conn.disconnect()
                            val arr = org.json.JSONArray(body)
                            val sentences = arr.optJSONArray(0)
                            val sb = StringBuilder()
                            if (sentences != null) {
                                for (i in 0 until sentences.length()) {
                                    sb.append(sentences.optJSONArray(i)?.optString(0) ?: "")
                                }
                            }
                            val parts = sb.toString().split("\n").map { it.trim() }
                            android.util.Log.d("SIGMA_TR", "Chunk in=${chunk.size} out=${parts.size} sample=${parts.firstOrNull()?.take(30)}")
                            if (parts.size == chunk.size) {
                                parts
                            } else {
                                kotlinx.coroutines.coroutineScope {
                                    chunk.map { line ->
                                        async {
                                            sem.acquire()
                                            try {
                                                translateSingleLineGtx(line)
                                            } finally {
                                                sem.release()
                                            }
                                        }
                                    }.map { it.await() }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SIGMA_TR", "Chunk translate error: ${e.message}")
                            kotlinx.coroutines.coroutineScope {
                                chunk.map { line ->
                                    async {
                                        sem.acquire()
                                        try {
                                            translateSingleLineGtx(line)
                                        } finally {
                                            sem.release()
                                        }
                                    }
                                }.map { it.await() }
                            }
                        }
                    }
                }
                deferreds.flatMap { it.await() }
            }
        }

    fun fetchLikes(username: String) {
        if (username.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val res = apiService.getLikes(username)
                val list = NetworkModule.parseTracksFlexible(res)
                _uiState.update { it.copy(likedTracks = list) }
            }
        }
    }

    fun fetchPlaylists(username: String) {
        if (username.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val res = apiService.getPlaylists(username)
                val list = NetworkModule.parsePlaylists(res)
                _uiState.update { it.copy(playlists = list) }
            }
        }
    }

    fun fetchHistory(username: String) {
        if (username.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val res = apiService.getHistory(username)
                val list = NetworkModule.parseTracksFlexible(res)
                _uiState.update { it.copy(historyTracks = list) }
            }
        }
    }

    fun fetchWrapped(username: String, period: String = _uiState.value.wrappedPeriod) {
        if (username.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val res = apiService.getWrappedStats(username, period)
                val stats = NetworkModule.parseWrapped(res, username)
                _uiState.update { it.copy(wrappedPeriod = period, wrappedSummary = stats) }
            }
        }
    }

    fun fetchLeaderboard() {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getLeaderboard()
                val list = NetworkModule.parseLeaderboard(res)
                _uiState.update { it.copy(leaderboard = list) }
            }
        }
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleOn
        playerManager.player.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleOn = next) }
    }

    fun cycleRepeatMode() {
        val cur = _uiState.value.repeatMode
        val next = when (cur) {
            0 -> 2 // REPEAT_MODE_ALL
            2 -> 1 // REPEAT_MODE_ONE
            else -> 0 // REPEAT_MODE_OFF
        }
        playerManager.player.repeatMode = next
        _uiState.update { it.copy(repeatMode = next) }
    }

    fun cycleSleepTimer() {
        val next = when (_uiState.value.sleepMinutes) {
            0 -> 15
            15 -> 30
            30 -> 60
            else -> 0
        }
        sleepJob?.cancel()
        _uiState.update { it.copy(sleepMinutes = next) }
        if (next > 0) {
            showToast("Sleep timer: $next menit")
            sleepJob = viewModelScope.launch {
                kotlinx.coroutines.delay(next * 60_000L)
                playerManager.player.pause()
                _uiState.update { it.copy(sleepMinutes = 0) }
                showToast("Sleep timer selesai")
            }
        } else {
            showToast("Sleep timer dimatikan")
        }
    }

    fun toggleLike(track: TrackDto) {
        val username = _uiState.value.user.username
        if (username.isBlank()) {
            showToast("Login dulu untuk menyukai lagu")
            return
        }
        val already = _uiState.value.likedTracks.any { it.id == track.id }
        _uiState.update { state ->
            val updated = if (already) {
                state.likedTracks.filterNot { it.id == track.id }
            } else {
                listOf(track) + state.likedTracks.filterNot { it.id == track.id }
            }
            state.copy(likedTracks = updated)
        }
        viewModelScope.launch {
            runCatching {
                val payload = NetworkModule.trackToJson(track, mapOf("username" to username))
                apiService.toggleLike(payload)
                fetchLikes(username)
            }.onFailure {
                showToast("Gagal memperbarui suka")
            }
        }
    }

    fun openArtist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        _uiState.update { it.copy(isLoadingArtist = true) }
        viewModelScope.launch {
            runCatching {
                val res = apiService.getArtist(clean)
                val detail = NetworkModule.parseArtist(res, clean)
                _uiState.update { it.copy(selectedArtist = detail, isLoadingArtist = false) }
            }.onFailure {
                _uiState.update { it.copy(isLoadingArtist = false) }
                showToast("Gagal memuat artis")
            }
        }
    }

    fun closeArtist() {
        _uiState.update { it.copy(selectedArtist = null, isLoadingArtist = false) }
    }

    fun openPlaylist(playlist: PlaylistSummary) {
        _uiState.update { it.copy(openedPlaylist = playlist, openedPlaylistTracks = emptyList()) }
        viewModelScope.launch {
            runCatching {
                val res = apiService.getPlaylistDetail(playlist.id)
                val list = NetworkModule.parseTracksFlexible(res)
                _uiState.update { it.copy(openedPlaylistTracks = list) }
            }.onFailure {
                showToast("Gagal memuat playlist")
            }
        }
    }

    fun closeOpenedPlaylist() {
        _uiState.update { it.copy(openedPlaylist = null, openedPlaylistTracks = emptyList()) }
    }

    fun createPlaylist(name: String, initialTrack: TrackDto? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val username = _uiState.value.user.username
        if (username.isBlank()) {
            showToast("Login dulu untuk membuat playlist")
            return
        }
        viewModelScope.launch {
            runCatching {
                val body = buildJsonObject {
                    put("username", username)
                    put("name", clean)
                }
                val res = apiService.createPlaylist(body)
                if (initialTrack != null) {
                    val newId = runCatching {
                        val obj = res.jsonObject
                        val idEl = obj["id"] ?: obj["playlist"]?.jsonObject?.get("id")
                        idEl?.jsonPrimitive?.content?.toIntOrNull() ?: -1
                    }.getOrDefault(-1)
                    if (newId > 0) {
                        val payload = NetworkModule.trackToJson(initialTrack, mapOf("username" to username))
                        apiService.addTrackToPlaylist(newId, payload)
                    }
                }
                fetchPlaylists(username)
                showToast("Playlist '$clean' dibuat")
            }.onFailure {
                showToast("Gagal membuat playlist")
            }
        }
    }

    fun deletePlaylist(playlistId: Int) {
        val username = _uiState.value.user.username
        _uiState.update { state ->
            val closed = state.openedPlaylist?.id == playlistId
            state.copy(
                playlists = state.playlists.filterNot { it.id == playlistId },
                openedPlaylist = if (closed) null else state.openedPlaylist,
                openedPlaylistTracks = if (closed) emptyList() else state.openedPlaylistTracks
            )
        }
        viewModelScope.launch {
            runCatching {
                if (username.isNotBlank()) {
                    apiService.deletePlaylistWithUser(playlistId, username)
                } else {
                    apiService.deletePlaylist(playlistId)
                }
                if (username.isNotBlank()) fetchPlaylists(username)
                showToast("Playlist dihapus")
            }
        }
    }

    fun importPlaylistUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        val username = _uiState.value.user.username
        if (username.isBlank()) {
            showToast("Login dulu untuk mengimpor playlist")
            return
        }
        viewModelScope.launch {
            runCatching {
                val body = buildJsonObject {
                    put("username", username)
                    put("url", clean)
                }
                apiService.importPlaylist(body)
                fetchPlaylists(username)
                showToast("Playlist berhasil diimpor")
            }.onFailure {
                showToast("Gagal mengimpor playlist")
            }
        }
    }

    fun addTrackToPlaylist(playlistId: Int, track: TrackDto) {
        val username = _uiState.value.user.username
        viewModelScope.launch {
            runCatching {
                val payload = NetworkModule.trackToJson(track, mapOf("username" to username))
                apiService.addTrackToPlaylist(playlistId, payload)
                if (_uiState.value.openedPlaylist?.id == playlistId) {
                    _uiState.update { state ->
                        state.copy(
                            openedPlaylistTracks = state.openedPlaylistTracks + track
                        )
                    }
                }
                showToast("Ditambahkan ke playlist")
            }.onFailure {
                showToast("Gagal menambahkan lagu")
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Int, track: TrackDto) {
        val username = _uiState.value.user.username
        _uiState.update { state ->
            if (state.openedPlaylist?.id == playlistId) {
                state.copy(openedPlaylistTracks = state.openedPlaylistTracks.filterNot { it.id == track.id })
            } else {
                state
            }
        }
        viewModelScope.launch {
            runCatching {
                apiService.removeTrackFromPlaylist(playlistId, track.id)
                if (username.isNotBlank()) fetchPlaylists(username)
            }
        }
    }

    private fun prewarmTracks(ids: List<String>) {
        val fresh = ids.map { it.trim() }.filter { it.isNotEmpty() && prewarmedIds.add(it) }.take(5)
        if (fresh.isEmpty()) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val base = NetworkModule.currentBaseUrl.trimEnd('/')
                val conn = java.net.URL("$base/api/prewarm").openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 4_000
                conn.readTimeout = 4_000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                val body = buildJsonObject {
                    put("ids", kotlinx.serialization.json.JsonArray(fresh.map { kotlinx.serialization.json.JsonPrimitive(it) }))
                }.toString()
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                conn.responseCode
                conn.disconnect()
            }
        }
    }

    fun playNext() {
        val state = _uiState.value
        val q = state.queue
        val cur = state.currentTrack ?: return
        if (q.isEmpty()) return
        val curIdx = q.indexOfFirst { it.id == cur.id }
        if (curIdx >= 0) {
            prewarmTracks(q.drop(curIdx + 1).take(3).map { it.id })
        }
        val nextTrack = if (state.shuffleOn && q.size > 1) {
            q.filter { it.id != cur.id }.random()
        } else {
            val idx = q.indexOfFirst { it.id == cur.id }
            if (idx >= 0 && idx + 1 < q.size) {
                q[idx + 1]
            } else if (state.repeatMode == 1 || q.size > 1) {
                q.first()
            } else {
                return
            }
        }
        selectAndPlay(nextTrack, q)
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
        selectAndPlay(prevTrack, q)
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun seekTo(ms: Long) = playerManager.seekTo(ms)
}
