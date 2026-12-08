package com.mp.musicplayer.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class LyricsResponse(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val syncedLyrics: String?,
    val plainLyrics: String?
)

/**
 * Remote service for searching synchronized and plain lyrics via LRCLIB API (https://lrclib.net).
 * Uses OkHttp with disk caching, explicit timeouts, and retryOnConnectionFailure off the Main thread.
 */
class LyricsApiService(
    private val cacheDir: File? = null
) {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10L, TimeUnit.SECONDS)
            .readTimeout(10L, TimeUnit.SECONDS)
            .writeTimeout(10L, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .apply {
                if (cacheDir != null) {
                    cache(Cache(File(cacheDir, "lyrics_http_cache"), HTTP_CACHE_SIZE_BYTES))
                }
            }
            .build()
    }

    suspend fun searchLyrics(
        trackName: String,
        artistName: String,
        albumName: String? = null,
        durationSec: Long? = null
    ): Result<LyricsResponse> = searchLyricsInternal(
        trackName = trackName,
        artistName = artistName,
        albumName = albumName,
        durationSec = durationSec,
        allowAlbumFallback = true
    )

    private suspend fun searchLyricsInternal(
        trackName: String,
        artistName: String,
        albumName: String?,
        durationSec: Long?,
        allowAlbumFallback: Boolean
    ): Result<LyricsResponse> = withContext(Dispatchers.IO) {
        try {
            val cleanAlbum = albumName?.trim()?.takeIf { it.isNotEmpty() && it != "Unknown Album" }
            val urlBuilder = "$BASE_URL/api/get".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", trackName.trim())
                .addQueryParameter("artist_name", artistName.trim())

            if (cleanAlbum != null) {
                urlBuilder.addQueryParameter("album_name", cleanAlbum)
            }

            if (durationSec != null && durationSec > 0L) {
                urlBuilder.addQueryParameter("duration", durationSec.toString())
            }

            val request = Request.Builder()
                .url(urlBuilder.build())
                .get()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()

            var shouldRetryWithoutAlbum = false
            val result = httpClient.newCall(request).awaitResponse().use { response ->
                val responseCode = response.code
                if (response.isSuccessful) {
                    val responseText = response.body?.string().orEmpty()
                    val json = JSONObject(responseText)

                    val parsed = LyricsResponse(
                        id = json.optLong("id", 0L),
                        trackName = json.optString("trackName", trackName),
                        artistName = json.optString("artistName", artistName),
                        syncedLyrics = if (json.has("syncedLyrics") && !json.isNull("syncedLyrics")) json.getString("syncedLyrics") else null,
                        plainLyrics = if (json.has("plainLyrics") && !json.isNull("plainLyrics")) json.getString("plainLyrics") else null
                    )
                    Result.success(parsed)
                } else if (responseCode == 404 && allowAlbumFallback && cleanAlbum != null) {
                    shouldRetryWithoutAlbum = true
                    null
                } else if (responseCode == 404) {
                    Result.failure(Exception("Lirik tidak ditemukan di LRCLIB (404)"))
                } else {
                    Result.failure(Exception("Gagal mengambil lirik (HTTP $responseCode)"))
                }
            }

            if (shouldRetryWithoutAlbum) {
                searchLyricsInternal(
                    trackName = trackName,
                    artistName = artistName,
                    albumName = null,
                    durationSec = durationSec,
                    allowAlbumFallback = false
                )
            } else {
                result ?: Result.failure(Exception("Lirik tidak ditemukan di LRCLIB (404)"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation {
            cancel()
        }
        enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) {
                    continuation.resume(response)
                } else {
                    response.close()
                }
            }

            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }
        })
    }

    companion object {
        private const val BASE_URL = "https://lrclib.net"
        private const val USER_AGENT = "Mp-MusicPlayer v1.0.0 (https://github.com/offlineplayer/mp)"
        private const val HTTP_CACHE_SIZE_BYTES = 5L * 1024L * 1024L
    }
}
