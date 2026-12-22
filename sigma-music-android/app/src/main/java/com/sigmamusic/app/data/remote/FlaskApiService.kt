package com.sigmamusic.app.data.remote

import com.sigmamusic.app.data.remote.dto.HomeResponseDto
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface FlaskApiService {
    @GET("api/home")
    suspend fun getHome(@Query("mood") mood: String = "all"): HomeResponseDto

    @GET("api/search")
    suspend fun searchRaw(@Query("q") query: String): JsonElement

    @POST("api/user/login")
    suspend fun loginUser(@Body body: JsonObject): JsonElement

    @POST("api/auth/google")
    suspend fun authGoogle(@Body body: JsonObject): JsonElement

    @POST("api/auth/email")
    suspend fun authEmail(@Body body: JsonObject): JsonElement

    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(@Body body: JsonObject): JsonElement

    @Multipart
    @POST("api/profile/media")
    suspend fun uploadProfileMedia(
        @Part("username") username: RequestBody,
        @Part("type") type: RequestBody,
        @Part file: MultipartBody.Part
    ): JsonElement

    @GET("api/likes")
    suspend fun getLikes(@Query("username") username: String): JsonElement

    @POST("api/likes")
    suspend fun toggleLike(@Body body: JsonObject): JsonElement

    @GET("api/playlists")
    suspend fun getPlaylists(@Query("username") username: String): JsonElement

    @POST("api/playlists")
    suspend fun createPlaylist(@Body body: JsonObject): JsonElement

    @POST("api/playlist/import")
    suspend fun importPlaylist(@Body body: JsonObject): JsonElement

    @GET("api/playlists/{id}")
    suspend fun getPlaylistDetail(@Path("id") id: Int): JsonElement

    @POST("api/playlists/{id}/tracks")
    suspend fun addTrackToPlaylist(@Path("id") id: Int, @Body body: JsonObject): JsonElement

        @DELETE("api/playlists/{id}/tracks/{videoId}")
    suspend fun removeTrackFromPlaylist(
        @Path("id") id: Int,
        @Path("videoId") videoId: String
    ): JsonElement

    @POST("api/playlists/{id}/tracks/remove")
    suspend fun removeTrackFromPlaylistPost(
        @Path("id") id: Int,
        @Body body: JsonObject
    ): JsonElement

        @DELETE("api/playlists/{id}")
    suspend fun deletePlaylistWithUser(
        @Path("id") id: Int,
        @Query("username") username: String
    ): JsonElement

    @POST("api/playlists/{id}/delete")
    suspend fun deletePlaylistPost(
        @Path("id") id: Int,
        @Body body: JsonObject
    ): JsonElement

    @DELETE("api/playlists/{id}")
    suspend fun deletePlaylist(@Path("id") id: Int): JsonElement

    @GET("api/history")
    suspend fun getHistory(@Query("username") username: String): JsonElement

    @POST("api/listen")
    suspend fun recordListen(@Body body: JsonObject): JsonElement

    @GET("api/leaderboard")
    suspend fun getLeaderboard(): JsonElement

    @GET("api/wrapped-stats")
    suspend fun getWrappedStats(
        @Query("username") username: String,
        @Query("period") period: String = "weekly"
    ): JsonElement

    @GET("api/lyrics")
    suspend fun getLyricsRaw(
        @Query("videoId") videoId: String,
        @Query("title") title: String,
        @Query("artist") artist: String
    ): JsonElement

    @POST("api/lyrics/translate")
    suspend fun translateLyrics(@Body body: JsonObject): JsonElement

    @GET("api/artist")
    suspend fun getArtist(@Query("name") name: String): JsonElement

    @GET("api/track/canvas")
    suspend fun getTrackCanvas(
        @Query("title") title: String,
        @Query("artist") artist: String,
        @Query("videoId") videoId: String
    ): JsonElement
}
