package com.mp.musicplayer.data.local.lyrics

import android.os.Environment
import com.mp.musicplayer.domain.model.LyricLine
import com.mp.musicplayer.domain.model.Track
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline repository to locate and parse .lrc lyric files for local audio tracks.
 */
class LrcRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun getLyricsForTrack(track: Track?): List<LyricLine> = withContext(ioDispatcher) {
        if (track == null) return@withContext emptyList()

        try {
            // 1. Try audio file path with .lrc extension in the same directory
            val audioPath = track.path
            if (!audioPath.isNullOrBlank()) {
                val audioFile = File(audioPath)
                if (audioFile.exists()) {
                    val lrcPath = audioPath.substringBeforeLast('.') + ".lrc"
                    val lrcFile = File(lrcPath)
                    if (lrcFile.exists() && lrcFile.canRead()) {
                        val result = LrcParser.parseFile(lrcFile)
                        if (result.isNotEmpty()) return@withContext result
                    }
                }
            }

            // 2. Search in common external storage directories
            val searchDirs = listOfNotNull(
                audioPath?.let { File(it).parentFile },
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            ).distinct()

            val possibleNames = listOf(
                "${track.title}.lrc",
                "${track.artist} - ${track.title}.lrc",
                "${track.title} - ${track.artist}.lrc"
            )

            for (dir in searchDirs) {
                if (dir.exists() && dir.isDirectory) {
                    for (name in possibleNames) {
                        val targetFile = File(dir, name)
                        if (targetFile.exists() && targetFile.canRead()) {
                            val result = LrcParser.parseFile(targetFile)
                            if (result.isNotEmpty()) return@withContext result
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Safe fallback if files are inaccessible or permission restricted
        }

        emptyList()
    }
}
