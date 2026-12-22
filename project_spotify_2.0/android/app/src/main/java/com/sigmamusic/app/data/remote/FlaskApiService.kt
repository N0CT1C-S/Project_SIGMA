package com.sigmamusic.app.data.remote

import com.sigmamusic.app.data.remote.dto.HomeResponseDto
import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET
import retrofit2.http.Query

interface FlaskApiService {
    @GET("api/home")
    suspend fun getHome(
        @Query("mood") mood: String = "all"
    ): HomeResponseDto

    @GET("api/search")
    suspend fun searchRaw(
        @Query("q") query: String
    ): JsonElement

    @GET("api/lyrics")
    suspend fun getLyricsRaw(
        @Query("videoId") videoId: String,
        @Query("title") title: String,
        @Query("artist") artist: String
    ): JsonElement
}
