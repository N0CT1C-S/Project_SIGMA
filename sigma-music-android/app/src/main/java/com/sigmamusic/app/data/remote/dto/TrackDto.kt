package com.sigmamusic.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TrackDto(
    @SerialName("videoId") val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val duration: String = "",
    @SerialName("thumbnail") val coverUrl: String? = null
)

@Serializable
data class HomeResponseDto(
    val mix: List<TrackDto> = emptyList(),
    val trending: List<TrackDto> = emptyList()
)

data class UserProfile(
    val username: String = "Sabil",
    val xp: Int = 0,
    val level: Int = 1,
    val streak: Int = 0,
    val avatarUrl: String = "",
    val bannerUrl: String = ""
)

data class PlaylistSummary(
    val id: Int,
    val title: String,
    val trackCount: Int = 0,
    val coverUrl: String? = null,
    val coverUrls: List<String> = emptyList()
)

data class LyricLine(
    val timeMs: Long? = null,
    val text: String,
    val romanized: String? = null,
    val translated: String? = null
)

data class LeaderboardEntry(
    val rank: Int,
    val username: String,
    val xp: Int,
    val level: Int,
    val streak: Int
)

data class WrappedSummary(
    val period: String = "weekly",
    val streakDays: Int = 0,
    val bestStreak: Int = 0,
    val last7Days: List<Boolean> = List(7) { false },
    val totalMinutes: Int = 0,
    val totalPlays: Int = 0,
    val uniqueArtists: Int = 0,
    val topArtist: String = "-",
    val topTrack: String = "-",
    val topTracks: List<TrackDto> = emptyList()
)

data class ArtistDetail(
    val name: String,
    val subscribers: String = "",
    val description: String = "",
    val avatarUrl: String? = null,
    val topSongs: List<TrackDto> = emptyList()
)
