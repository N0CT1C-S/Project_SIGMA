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
