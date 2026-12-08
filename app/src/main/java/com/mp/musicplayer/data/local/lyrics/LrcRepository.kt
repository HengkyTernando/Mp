package com.mp.musicplayer.data.local.lyrics

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import androidx.core.net.toUri
import com.mp.musicplayer.data.local.database.LyricDao
import com.mp.musicplayer.data.local.database.LyricEntity
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.Track
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * Scoped-Storage safe repository for loading, extracting (ID3 USLT), importing (SAF),
 * and caching lyrics in Room and an in-memory [LruCache] without direct java.io.File filesystem access.
 */
class LrcRepository(
    private val contentResolver: ContentResolver,
    private val lyricDao: LyricDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val lyricsCache = object : LruCache<Long, List<LyricLine>>(100) {}

    suspend fun getLyricsForTrack(track: Track?): List<LyricLine> = withContext(ioDispatcher) {
        if (track == null) return@withContext emptyList()

        synchronized(lyricsCache) {
            lyricsCache.get(track.id)
        }?.let { return@withContext it }

        // 1. Check Room cache first (stores SAF-imported, MediaStore .lrc, or extracted ID3 lyrics)
        val cached = lyricDao.getLyrics(track.id)
        if (cached != null && cached.lrcContent.isNotBlank()) {
            val parsedCached = LrcParser.parseFlexibleAsync(cached.lrcContent, defaultDispatcher)
            if (parsedCached.isNotEmpty()) {
                synchronized(lyricsCache) { lyricsCache.put(track.id, parsedCached) }
                return@withContext parsedCached
            }
        }

        // 2. Query MediaStore.Files via ContentResolver for matching .lrc files
        val mediaStoreLrc = queryMediaStoreLrcContent(track)
        if (!mediaStoreLrc.isNullOrBlank()) {
            val parsed = LrcParser.parseFlexibleAsync(mediaStoreLrc, defaultDispatcher)
            if (parsed.isNotEmpty()) {
                lyricDao.upsertLyrics(LyricEntity(trackId = track.id, lrcContent = mediaStoreLrc))
                synchronized(lyricsCache) { lyricsCache.put(track.id, parsed) }
                return@withContext parsed
            }
        }

        // 3. Extract embedded ID3v2 USLT lyrics directly from ContentResolver InputStream
        val embeddedLyrics = extractEmbeddedId3Lyrics(track.uri.toUri())
        if (!embeddedLyrics.isNullOrBlank()) {
            val parsed = LrcParser.parseFlexibleAsync(embeddedLyrics, defaultDispatcher)
            if (parsed.isNotEmpty()) {
                lyricDao.upsertLyrics(LyricEntity(trackId = track.id, lrcContent = embeddedLyrics))
                synchronized(lyricsCache) { lyricsCache.put(track.id, parsed) }
                return@withContext parsed
            }
        }

        synchronized(lyricsCache) { lyricsCache.put(track.id, emptyList()) }
        emptyList()
    }

    suspend fun saveLyricsToRoom(
        trackId: Long,
        lrcContent: String
    ): List<LyricLine> = withContext(ioDispatcher) {
        if (lrcContent.isBlank()) return@withContext emptyList()

        lyricDao.upsertLyrics(
            LyricEntity(
                trackId = trackId,
                lrcContent = lrcContent
            )
        )

        val parsed = LrcParser.parseFlexibleAsync(lrcContent, defaultDispatcher)
        synchronized(lyricsCache) { lyricsCache.put(trackId, parsed) }
        parsed
    }

    suspend fun importLyricsFromSafUri(
        trackId: Long,
        safUri: Uri
    ): List<LyricLine> = withContext(ioDispatcher) {
        val rawText = runCatching {
            contentResolver.openInputStream(safUri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()

        val parsed = LrcParser.parseFlexibleAsync(rawText, defaultDispatcher)
        if (parsed.isNotEmpty()) {
            lyricDao.upsertLyrics(
                LyricEntity(
                    trackId = trackId,
                    lrcContent = rawText
                )
            )
            synchronized(lyricsCache) { lyricsCache.put(trackId, parsed) }
        }
        parsed
    }

    private fun queryMediaStoreLrcContent(track: Track): String? {
        val audioBaseName = track.path
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }

        val candidateNames = listOfNotNull(
            audioBaseName?.let { "$it.lrc" },
            "${track.title}.lrc",
            "${track.artist} - ${track.title}.lrc",
            "${track.title} - ${track.artist}.lrc"
        ).distinct()

        if (candidateNames.isEmpty()) return null

        val placeholders = candidateNames.joinToString(",") { "?" }
        val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} IN ($placeholders)"
        val collectionUri = MediaStore.Files.getContentUri("external")

        return try {
            contentResolver.query(
                collectionUri,
                arrayOf(MediaStore.Files.FileColumns._ID),
                selection,
                candidateNames.toTypedArray(),
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                while (cursor.moveToNext()) {
                    val fileId = cursor.getLong(idCol)
                    val fileUri = ContentUris.withAppendedId(collectionUri, fileId)
                    val content = runCatching {
                        contentResolver.openInputStream(fileUri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                    if (!content.isNullOrBlank()) {
                        return@use content
                    }
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Parses ID3v2.3 / ID3v2.4 USLT (Unsynchronised Lyrics) frame from a ContentResolver stream.
     */
    private fun extractEmbeddedId3Lyrics(audioUri: Uri): String? {
        return try {
            contentResolver.openInputStream(audioUri)?.use { input ->
                val header = ByteArray(10)
                if (input.read(header) < 10) return null
                if (header[0] != 'I'.code.toByte() ||
                    header[1] != 'D'.code.toByte() ||
                    header[2] != '3'.code.toByte()
                ) {
                    return null
                }

                val majorVersion = header[3].toInt() and 0xFF
                if (majorVersion !in 3..4) return null

                val tagSize = decodeSynchsafeInt(header, 6)
                    .coerceAtMost(MAX_ID3_READ_BYTES)
                if (tagSize <= 0) return null

                val tagBytes = ByteArray(tagSize)
                var totalRead = 0
                while (totalRead < tagSize) {
                    val read = input.read(tagBytes, totalRead, tagSize - totalRead)
                    if (read <= 0) break
                    totalRead += read
                }

                var offset = 0
                while (offset + 10 <= totalRead) {
                    val frameId = String(tagBytes, offset, 4, StandardCharsets.ISO_8859_1)
                    if (frameId.all { it == '\u0000' }) break

                    val frameSize = if (majorVersion == 4) {
                        decodeSynchsafeInt(tagBytes, offset + 4)
                    } else {
                        decodeBigEndianInt(tagBytes, offset + 4)
                    }

                    offset += 10
                    if (frameSize <= 0 || offset + frameSize > totalRead) break

                    if (frameId == "USLT") {
                        val lyrics = decodeUsltPayload(tagBytes, offset, frameSize)
                        if (!lyrics.isNullOrBlank()) return lyrics
                    }
                    offset += frameSize
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeUsltPayload(data: ByteArray, start: Int, length: Int): String? {
        if (length <= 4) return null
        val encodingByte = data[start].toInt() and 0xFF
        val charset: Charset = when (encodingByte) {
            0 -> StandardCharsets.ISO_8859_1
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.UTF_8
        }

        // Skip 1 byte encoding + 3 bytes language code
        var cursor = start + 4
        val end = start + length
        val isTwoByteEncoding = encodingByte == 1 || encodingByte == 2

        // Skip content descriptor (null-terminated)
        if (isTwoByteEncoding) {
            while (cursor + 1 < end) {
                if (data[cursor] == 0.toByte() && data[cursor + 1] == 0.toByte()) {
                    cursor += 2
                    break
                }
                cursor += 2
            }
        } else {
            while (cursor < end) {
                if (data[cursor] == 0.toByte()) {
                    cursor += 1
                    break
                }
                cursor += 1
            }
        }

        if (cursor >= end) return null
        return String(data, cursor, end - cursor, charset)
            .trimEnd('\u0000')
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private fun decodeSynchsafeInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun decodeBigEndianInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }

    companion object {
        private const val MAX_ID3_READ_BYTES = 512 * 1024
    }
}
