package com.sigmamusic.app.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.sigmamusic.app.data.remote.dto.TrackDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

object NetworkModule {
    // Ganti ke "http://192.168.1.14:5000/" jika pakai Wi-Fi lokal tanpa tunnel
    const val BASE_URL = "https://popular-her-henry-bible.trycloudflare.com/"

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun createApiService(baseUrl: String = BASE_URL): FlaskApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FlaskApiService::class.java)
    }

    fun buildStreamUrl(videoId: String): String = "${BASE_URL}api/stream/$videoId"

    fun parseTracksFlexible(element: JsonElement): List<TrackDto> {
        val array: JsonArray = when (element) {
            is JsonArray -> element
            is JsonObject -> {
                element["songs"]?.jsonArray
                    ?: element["results"]?.jsonArray
                    ?: element["tracks"]?.jsonArray
                    ?: element["items"]?.jsonArray
                    ?: JsonArray(emptyList())
            }
            else -> JsonArray(emptyList())
        }
        return array.mapNotNull { item ->
            runCatching { json.decodeFromJsonElement<TrackDto>(item) }.getOrNull()
        }
    }

    fun parseLyricsFlexible(element: JsonElement): String {
        return when (element) {
            is JsonObject -> {
                element["lyrics"]?.jsonPrimitive?.contentOrNull
                    ?: element["plainLyrics"]?.jsonPrimitive?.contentOrNull
                    ?: element["syncedLyrics"]?.jsonPrimitive?.contentOrNull
                    ?: "Lirik tidak tersedia untuk lagu ini."
            }
            else -> "Lirik tidak tersedia untuk lagu ini."
        }
    }
}
