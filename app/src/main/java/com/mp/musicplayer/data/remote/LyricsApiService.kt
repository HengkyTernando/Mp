package com.mp.musicplayer.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricsResponse(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val syncedLyrics: String?,
    val plainLyrics: String?
)

/**
 * Remote service for searching synchronized and plain lyrics via LRCLIB API (https://lrclib.net).
 */
class LyricsApiService {

    suspend fun searchLyrics(
        trackName: String,
        artistName: String,
        albumName: String? = null,
        durationSec: Long? = null
    ): Result<LyricsResponse> = withContext(Dispatchers.IO) {
        try {
            val encodedTrack = URLEncoder.encode(trackName.trim(), "UTF-8")
            val encodedArtist = URLEncoder.encode(artistName.trim(), "UTF-8")

            val queryParams = mutableListOf(
                "track_name=$encodedTrack",
                "artist_name=$encodedArtist"
            )

            if (!albumName.isNullOrBlank() && albumName != "Unknown Album") {
                val encodedAlbum = URLEncoder.encode(albumName.trim(), "UTF-8")
                queryParams.add("album_name=$encodedAlbum")
            }

            if (durationSec != null && durationSec > 0) {
                queryParams.add("duration=$durationSec")
            }

            val urlString = "$BASE_URL/api/get?${queryParams.joinToString("&")}"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            if (responseCode == 200) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)

                val response = LyricsResponse(
                    id = json.optLong("id", 0L),
                    trackName = json.optString("trackName", trackName),
                    artistName = json.optString("artistName", artistName),
                    syncedLyrics = if (json.has("syncedLyrics") && !json.isNull("syncedLyrics")) json.getString("syncedLyrics") else null,
                    plainLyrics = if (json.has("plainLyrics") && !json.isNull("plainLyrics")) json.getString("plainLyrics") else null
                )
                Result.success(response)
            } else if (responseCode == 404) {
                // If query with album returned 404, fallback to search without album_name
                if (!albumName.isNullOrBlank() && albumName != "Unknown Album") {
                    searchLyrics(
                        trackName = trackName,
                        artistName = artistName,
                        albumName = null,
                        durationSec = durationSec
                    )
                } else {
                    Result.failure(Exception("Lirik tidak ditemukan di LRCLIB (404)"))
                }
            } else {
                Result.failure(Exception("Gagal mengambil lirik (HTTP $responseCode)"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val BASE_URL = "https://lrclib.net"
        private const val USER_AGENT = "Mp-MusicPlayer v1.0.0 (https://github.com/offlineplayer/mp)"
    }
}
