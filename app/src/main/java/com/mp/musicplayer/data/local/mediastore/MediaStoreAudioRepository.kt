package com.mp.musicplayer.data.local.mediastore

import android.content.ContentResolver
import android.content.ContentUris
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.repository.MusicRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Offline MediaStore implementation of [MusicRepository] that scans local audio files.
 */
class MediaStoreAudioRepository(
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MusicRepository {

    private val audioCollectionUri: Uri
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    override fun observeTracks(): Flow<List<Track>> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                launch {
                    trySend(queryTracks())
                }
            }
        }

        trySend(queryTracks())
        contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )

        awaitClose {
            contentResolver.unregisterContentObserver(observer)
        }
    }.flowOn(ioDispatcher)

    override suspend fun getAllTracks(): List<Track> = withContext(ioDispatcher) {
        queryTracks()
    }

    override suspend fun getTrackById(trackId: Long): Track? = withContext(ioDispatcher) {
        queryTracks(
            extraSelection = "${MediaStore.Audio.Media._ID} = ?",
            extraSelectionArgs = arrayOf(trackId.toString())
        ).firstOrNull()
    }

    override suspend fun getTracksByIds(trackIds: List<Long>): List<Track> = withContext(ioDispatcher) {
        if (trackIds.isEmpty()) return@withContext emptyList()
        val idSet = trackIds.toSet()
        val tracksById = queryTracks()
            .filter { it.id in idSet }
            .associateBy { it.id }

        trackIds.mapNotNull { tracksById[it] }
    }

    override suspend fun getTracksByAlbum(albumId: Long): List<Track> = withContext(ioDispatcher) {
        queryTracks(
            extraSelection = "${MediaStore.Audio.Media.ALBUM_ID} = ?",
            extraSelectionArgs = arrayOf(albumId.toString()),
            sortOrder = "${MediaStore.Audio.Media.TRACK} ASC, ${MediaStore.Audio.Media.TITLE} ASC"
        )
    }

    override suspend fun getTracksByArtist(artist: String): List<Track> = withContext(ioDispatcher) {
        queryTracks(
            extraSelection = "${MediaStore.Audio.Media.ARTIST} = ?",
            extraSelectionArgs = arrayOf(artist)
        )
    }

    override suspend fun searchTracks(query: String): List<Track> = withContext(ioDispatcher) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext queryTracks()

        val pattern = "%$trimmed%"
        queryTracks(
            extraSelection = "(${MediaStore.Audio.Media.TITLE} LIKE ? OR ${MediaStore.Audio.Media.ARTIST} LIKE ? OR ${MediaStore.Audio.Media.ALBUM} LIKE ?)",
            extraSelectionArgs = arrayOf(pattern, pattern, pattern)
        )
    }

    private fun queryTracks(
        extraSelection: String? = null,
        extraSelectionArgs: Array<String>? = null,
        sortOrder: String = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    ): List<Track> {
        val selection = if (extraSelection != null) {
            "$BASE_SELECTION AND $extraSelection"
        } else {
            BASE_SELECTION
        }

        val tracks = mutableListOf<Track>()

        try {
            contentResolver.query(
                audioCollectionUri,
                AUDIO_PROJECTION,
                selection,
                extraSelectionArgs,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val trackNumberColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn).orEmpty().ifBlank { UNKNOWN_TITLE }
                    val artist = cursor.getString(artistColumn)
                        ?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
                        ?: UNKNOWN_ARTIST
                    val album = cursor.getString(albumColumn)
                        ?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
                        ?: UNKNOWN_ALBUM
                    val albumId = cursor.getLong(albumIdColumn)
                    val duration = cursor.getLong(durationColumn)
                    val rawTrackNumber = cursor.getInt(trackNumberColumn)
                    val path = if (dataColumn >= 0) cursor.getString(dataColumn) else null
                    val normalizedTrackNumber = if (rawTrackNumber >= 1000) {
                        rawTrackNumber % 1000
                    } else {
                        rawTrackNumber
                    }

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(ALBUM_ART_CONTENT_URI, albumId).toString()
                    } else {
                        null
                    }

                    tracks += Track(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        duration = duration,
                        uri = contentUri,
                        albumArtUri = albumArtUri,
                        trackNumber = normalizedTrackNumber,
                        path = path
                    )
                }
            }
        } catch (_: SecurityException) {
            // Audio storage permission has not been granted yet.
            return emptyList()
        }

        return tracks
    }

    companion object {
        private val ALBUM_ART_CONTENT_URI: Uri =
            Uri.parse("content://media/external/audio/albumart")

        private const val UNKNOWN_TITLE = "Unknown Title"
        private const val UNKNOWN_ARTIST = "Unknown Artist"
        private const val UNKNOWN_ALBUM = "Unknown Album"

        private const val BASE_SELECTION =
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"

        @Suppress("DEPRECATION")
        private val AUDIO_PROJECTION = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DATA
        )
    }
}
