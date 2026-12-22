package com.sigmamusic.app.data.remote

import com.sigmamusic.app.data.remote.dto.TrackDto
import retrofit2.http.GET
import retrofit2.http.Query

interface FlaskApiService {
    @GET("api/tracks")
    suspend fun getHomeTracks(): List<TrackDto>

    @GET("api/search")
    suspend fun searchTracks(
        @Query("q") query: String
    ): List<TrackDto>
}
