package com.sigmamusic.app.data.remote

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.sigmamusic.app.data.remote.dto.ArtistDetail
import com.sigmamusic.app.data.remote.dto.LeaderboardEntry
import com.sigmamusic.app.data.remote.dto.LyricLine
import com.sigmamusic.app.data.remote.dto.PlaylistSummary
import com.sigmamusic.app.data.remote.dto.TrackDto
import com.sigmamusic.app.data.remote.dto.UserProfile
import com.sigmamusic.app.data.remote.dto.WrappedSummary
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object NetworkModule {
    const val DEFAULT_LOCAL_URL = "https://sigamamusic.duckdns.org/"
    private const val PREFS_NAME = "sigma_music_prefs"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_USERNAME = "username"

    @Volatile
    var currentBaseUrl: String = DEFAULT_LOCAL_URL
        private set

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private fun JsonElement?.asObj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.asArr(): JsonArray? = this as? JsonArray
    private fun JsonElement?.asStr(): String? = (this as? JsonPrimitive)?.contentOrNull
    private fun JsonElement?.asInt(): Int? = (this as? JsonPrimitive)?.intOrNull
    private fun JsonElement?.asLong(): Long? = (this as? JsonPrimitive)?.longOrNull
    private fun JsonElement?.asBool(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull

    fun repairTextEncoding(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var out = raw.trim()
        runCatching {
            val bytes = out.toByteArray(Charsets.ISO_8859_1)
            val fixed = String(bytes, Charsets.UTF_8)
            val badOrig = out.count { it == '\uFFFD' || (it.code in 0x80..0x9F) }
            val badFixed = fixed.count { it == '\uFFFD' || (it.code in 0x80..0x9F) }
            if (!fixed.contains('\uFFFD') && badFixed <= badOrig) {
                out = fixed
            }
        }
        out = out.replace("\uFFFD", "").trim()
        return out.ifBlank { "Playlist Σ-Music" }
    }

    private val googleThumbSizeRegex = Regex("""=w\d+-h\d+[^&?]*""")
    private val googleSquareSizeRegex = Regex("""=s\d+[^&?]*""")
    private val ytThumbFileRegex = Regex("""/(?:default|mqdefault|hqdefault|sddefault|maxresdefault)(?:_\d+)?\.jpg""")

    fun upgradeCoverUrl(rawUrl: String?): String? {
        return coverUrlCandidates(rawUrl).firstOrNull()
    }

    fun coverUrlCandidates(rawUrl: String?): List<String> {
        if (rawUrl.isNullOrBlank()) return emptyList()
        val original = rawUrl.trim()
        val candidates = mutableListOf<String>()

        if (googleThumbSizeRegex.containsMatchIn(original)) {
            candidates += original.replace(googleThumbSizeRegex, "=w1200-h1200-l95-rj")
        } else if (googleSquareSizeRegex.containsMatchIn(original) &&
            (original.contains("googleusercontent.com") || original.contains("ggpht.com"))
        ) {
            candidates += original.replace(googleSquareSizeRegex, "=w1200-h1200-l95-rj")
        }

        if (original.contains("ytimg.com") && ytThumbFileRegex.containsMatchIn(original)) {
            candidates += original.replace(ytThumbFileRegex, "/maxresdefault.jpg")
            candidates += original.replace(ytThumbFileRegex, "/sddefault.jpg")
            candidates += original.replace(ytThumbFileRegex, "/hqdefault.jpg")
        }

        candidates += original
        return candidates.distinct()
    }

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_BASE_URL, DEFAULT_LOCAL_URL) ?: DEFAULT_LOCAL_URL
        currentBaseUrl = normalizeUrl(saved)
    }

    fun getSavedUsername(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USERNAME, "Sabil")?.takeIf { it.isNotBlank() } ?: "Sabil"
    }

    fun saveUsername(context: Context, username: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USERNAME, username.trim().ifEmpty { "Sabil" })
            .apply()
    }

    fun saveUserProfile(
        context: Context,
        username: String,
        avatarUrl: String,
        bannerUrl: String,
        level: Int,
        xp: Int,
        streak: Int
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USERNAME, username.trim().ifEmpty { "Sabil" })
            .putString("profile_avatar_url", avatarUrl)
            .putString("profile_banner_url", bannerUrl)
            .putInt("profile_level", level)
            .putInt("profile_xp", xp)
            .putInt("profile_streak", streak)
            .apply()
    }

    fun getSavedProfileAvatar(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("profile_avatar_url", "").orEmpty()

    fun getSavedProfileBanner(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("profile_banner_url", "").orEmpty()

    fun getSavedProfileLevel(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt("profile_level", 1)

    fun getSavedProfileXp(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt("profile_xp", 0)

    fun getSavedProfileStreak(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt("profile_streak", 0)

    fun updateBaseUrl(context: Context, rawUrl: String): String {
        val clean = normalizeUrl(rawUrl)
        currentBaseUrl = clean
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, clean)
            .apply()
        return clean
    }

    private fun normalizeUrl(url: String): String {
        val trimmed = url.trim().ifEmpty { DEFAULT_LOCAL_URL }
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    fun createApiService(baseUrl: String = currentBaseUrl): FlaskApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizeUrl(baseUrl))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FlaskApiService::class.java)
    }

    fun buildStreamUrl(videoId: String): String = "${currentBaseUrl}api/stream/$videoId"

    fun buildMvStreamUrl(videoId: String): String {
        val encoded = URLEncoder.encode(videoId, "UTF-8")
        return "${currentBaseUrl}api/mv-stream?video_id=$encoded&proxy=1"
    }

    fun trackToJson(track: TrackDto, extra: Map<String, String> = emptyMap()): JsonObject = buildJsonObject {
        extra.forEach { (k, v) -> put(k, v) }
        put("videoId", track.id)
        put("title", track.title)
        put("artist", track.artist)
        put("album", track.album)
        put("duration", track.duration)
        put("thumbnail", track.coverUrl ?: "")
    }

    fun parseTracksFlexible(element: JsonElement?): List<TrackDto> {
        val obj = element.asObj()
        val array: JsonArray = element.asArr()
            ?: obj?.get("results").asArr()
            ?: obj?.get("likes").asArr()
            ?: obj?.get("history").asArr()
            ?: obj?.get("tracks").asArr()
            ?: obj?.get("songs").asArr()
            ?: obj?.get("items").asArr()
            ?: JsonArray(emptyList())

        return array.mapNotNull { item ->
            runCatching { json.decodeFromJsonElement<TrackDto>(item) }.getOrElse {
                val itemObj = item.asObj() ?: return@getOrElse null
                val vid = itemObj["videoId"].asStr()
                    ?: itemObj["video_id"].asStr()
                    ?: return@getOrElse null
                TrackDto(
                    id = vid,
                    title = itemObj["title"].asStr() ?: "Unknown",
                    artist = itemObj["artist"].asStr() ?: "Unknown",
                    album = itemObj["album"].asStr() ?: "",
                    duration = itemObj["duration"].asStr() ?: "",
                    coverUrl = itemObj["cover_url"].asStr()
                        ?: itemObj["thumbnail"].asStr()
                        ?: itemObj["thumbnail_url"].asStr()
                        ?: itemObj["cover"].asStr()
                )
            }
        }
    }

    fun parseUserProfile(element: JsonElement?, fallbackName: String): UserProfile {
        val root = element.asObj() ?: return UserProfile(username = fallbackName)
        val userObj = root["user"].asObj() ?: root
        val base = currentBaseUrl.trimEnd('/')
        fun resolveMedia(raw: String?): String {
            val clean = raw?.trim().orEmpty()
            if (clean.isEmpty()) return ""
            return if (clean.startsWith("http://") || clean.startsWith("https://")) clean
            else if (clean.startsWith("/")) "$base$clean"
            else "$base/$clean"
        }
        val avatar = resolveMedia(
            userObj["avatar_url"].asStr()
                ?: userObj["avatarUrl"].asStr()
                ?: userObj["avatar"].asStr()
                ?: root["avatar_url"].asStr()
                ?: root["avatarUrl"].asStr()
        )
        val banner = resolveMedia(
            userObj["banner_url"].asStr()
                ?: userObj["bannerUrl"].asStr()
                ?: userObj["banner"].asStr()
                ?: root["banner_url"].asStr()
                ?: root["bannerUrl"].asStr()
        )
        return UserProfile(
            username = userObj["username"].asStr() ?: fallbackName,
            xp = userObj["xp"].asInt() ?: 0,
            level = userObj["level"].asInt() ?: 1,
            streak = userObj["current_streak"].asInt()
                ?: userObj["streak"].asInt()
                ?: 0,
            avatarUrl = avatar,
            bannerUrl = banner
        )
    }

    fun parsePlaylists(element: JsonElement?): List<PlaylistSummary> {
        val array = element.asArr()
            ?: element.asObj()?.get("playlists").asArr()
            ?: JsonArray(emptyList())

        return array.mapNotNull { el ->
            val obj = el.asObj() ?: return@mapNotNull null
            val id = obj["id"].asInt() ?: return@mapNotNull null
            val rawTitle = obj["title"].asStr() ?: obj["name"].asStr() ?: "Playlist #$id"
            val tracksInObj = parseTracksFlexible(obj["tracks"] ?: obj["songs"] ?: obj["items"])
            val thumbsFromArr = (
                obj["cover_urls"].asArr()
                    ?: obj["covers"].asArr()
                    ?: obj["thumbnails"].asArr()
            )?.mapNotNull { it.asStr()?.takeIf { u -> u.isNotBlank() } }
                .orEmpty()
            val singleCover = obj["cover_url"].asStr()
                ?: obj["cover"].asStr()
                ?: obj["thumbnail"].asStr()
            val mergedCovers = (
                tracksInObj.mapNotNull { it.coverUrl?.takeIf { u -> u.isNotBlank() } } +
                    thumbsFromArr +
                    listOfNotNull(singleCover?.takeIf { it.isNotBlank() })
                ).distinct().take(4)

            PlaylistSummary(
                id = id,
                title = repairTextEncoding(rawTitle).ifBlank { "Playlist #$id" },
                trackCount = maxOf(obj["track_count"].asInt() ?: obj["count"].asInt() ?: 0, tracksInObj.size),
                coverUrl = mergedCovers.firstOrNull() ?: singleCover,
                coverUrls = mergedCovers
            )
        }
    }

    fun parseLeaderboard(element: JsonElement?): List<LeaderboardEntry> {
        val array = element.asArr()
            ?: element.asObj()?.get("leaderboard").asArr()
            ?: element.asObj()?.get("users").asArr()
            ?: JsonArray(emptyList())

        return array.mapIndexedNotNull { idx, el ->
            val obj = el.asObj() ?: return@mapIndexedNotNull null
            val name = obj["username"].asStr() ?: return@mapIndexedNotNull null
            LeaderboardEntry(
                rank = idx + 1,
                username = name,
                xp = obj["xp"].asInt() ?: 0,
                level = obj["level"].asInt() ?: 1,
                streak = obj["current_streak"].asInt() ?: obj["streak"].asInt() ?: 0
            )
        }
    }

    fun parseWrapped(element: JsonElement?, period: String): WrappedSummary {
        val obj = element.asObj() ?: return WrappedSummary(period = period)
        val tracksArr = obj["top_tracks"].asArr() ?: obj["topTracks"].asArr()
        val parsedTracks = parseTracksFlexible(tracksArr)

        val topArtist = obj["top_artist"].asObj()?.get("name").asStr()
            ?: obj["top_artist"].asStr()
            ?: obj["topArtist"].asStr()
            ?: parsedTracks.firstOrNull()?.artist
            ?: "-"

        val topTrack = obj["top_track"].asObj()?.get("title").asStr()
            ?: obj["top_track"].asStr()
            ?: obj["topTrack"].asStr()
            ?: parsedTracks.firstOrNull()?.title
            ?: "-"

        val daysRaw = obj["last_7_days"].asArr()?.map { it.asBool() ?: false }
        val normalized7Days = if (daysRaw != null && daysRaw.size == 7) daysRaw else List(7) { false }

        val uniqueArtistsCount = obj["unique_artists"].asInt()
            ?: parsedTracks.map { it.artist.trim() }.filter { it.isNotEmpty() }.distinct().size

        return WrappedSummary(
            period = period,
            streakDays = obj["streak_days"].asInt() ?: obj["streak"].asInt() ?: 0,
            bestStreak = obj["best_streak"].asInt() ?: obj["streak_days"].asInt() ?: 0,
            last7Days = normalized7Days,
            totalMinutes = obj["total_minutes"].asInt()
                ?: obj["minutes"].asInt()
                ?: ((obj["total_seconds"].asInt() ?: 0) / 60),
            totalPlays = obj["total_plays"].asInt() ?: obj["plays"].asInt() ?: 0,
            uniqueArtists = uniqueArtistsCount,
            topArtist = topArtist,
            topTrack = topTrack,
            topTracks = parsedTracks
        )
    }

    fun parseArtist(element: JsonElement?, fallbackName: String): ArtistDetail {
        val obj = element.asObj() ?: return ArtistDetail(name = fallbackName)
        val songsArr = obj["topSongs"].asArr()
            ?: obj["top_songs"].asArr()
            ?: obj["topTracks"].asArr()
            ?: obj["top_tracks"].asArr()
            ?: obj["songs"].asArr()
            ?: obj["tracks"].asArr()

        return ArtistDetail(
            name = obj["name"].asStr() ?: fallbackName,
            subscribers = obj["subscribers"].asStr() ?: "",
            description = obj["description"].asStr() ?: "",
            avatarUrl = obj["avatar"].asStr() ?: obj["thumbnail"].asStr(),
            topSongs = parseTracksFlexible(songsArr)
        )
    }

    fun parseMvVideoId(element: JsonElement?, fallbackVideoId: String): String {
        val obj = element.asObj() ?: return fallbackVideoId
        val mvObj = obj["mv"].asObj()
        return obj["mvVideoId"].asStr()?.takeIf { it.isNotBlank() }
            ?: obj["mv_video_id"].asStr()?.takeIf { it.isNotBlank() }
            ?: mvObj?.get("videoId").asStr()?.takeIf { it.isNotBlank() }
            ?: obj["videoId"].asStr()?.takeIf { it.isNotBlank() }
            ?: fallbackVideoId
    }

    private val lrcRegex = Regex("""\[(\d+):(\d+(?:\.\d+)?)\](.*)""")

    fun parseLyricsStructured(element: JsonElement?): List<LyricLine> {
        val obj = element.asObj() ?: return emptyList()

        val syncedRaw = obj["synced"].asStr()
            ?: obj["syncedLyrics"].asStr()
            ?: obj["lyrics"].asStr()
            ?: ""

        if (syncedRaw.isNotBlank()) {
            val lines = syncedRaw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { parseSingleLrcLine(it) }
            if (lines.isNotEmpty()) return lines
        }

        val syncedArray = obj["synced"].asArr() ?: obj["lines"].asArr()
        if (syncedArray != null && syncedArray.isNotEmpty()) {
            val parsed = syncedArray.mapNotNull { item ->
                val itemObj = item.asObj()
                if (itemObj != null) {
                    val txt = itemObj["text"].asStr() ?: itemObj["line"].asStr() ?: return@mapNotNull null
                    val timeMs = itemObj["timeMs"].asLong()
                        ?: itemObj["startTimeMs"].asLong()
                        ?: itemObj["time"].asStr()?.toDoubleOrNull()?.times(1000)?.toLong()
                    LyricLine(
                        timeMs = timeMs,
                        text = txt,
                        romanized = itemObj["romanized"].asStr(),
                        translated = itemObj["translated"].asStr()
                    )
                } else {
                    val raw = item.asStr() ?: return@mapNotNull null
                    parseSingleLrcLine(raw)
                }
            }
            if (parsed.isNotEmpty()) return parsed
        }

        val plainRaw = obj["plain"].asStr() ?: obj["plainLyrics"].asStr() ?: ""
        if (plainRaw.isNotBlank()) {
            return plainRaw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { parseSingleLrcLine(it) }
        }

        return emptyList()
    }

    private fun parseSingleLrcLine(line: String): LyricLine {
        val match = lrcRegex.find(line)
        return if (match != null) {
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toDoubleOrNull() ?: 0.0
            val text = match.groupValues[3].trim().ifEmpty { "♪" }
            LyricLine(timeMs = min * 60_000L + (sec * 1000.0).toLong(), text = text)
        } else {
            LyricLine(timeMs = null, text = line)
        }
    }

    fun parseTranslations(element: JsonElement?): List<String> {
        val arr = element.asArr()
            ?: element.asObj()?.get("translations").asArr()
            ?: element.asObj()?.get("lines").asArr()
            ?: JsonArray(emptyList())

        return arr.map { it.asStr() ?: "" }
    }
}
