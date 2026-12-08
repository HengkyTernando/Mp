package com.mp.musicplayer.data.local.mediastore

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.mp.musicplayer.domain.model.Track
import com.mp.musicplayer.domain.model.formatArtists
import com.mp.musicplayer.domain.repository.MusicRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Offline MediaStore implementation of [MusicRepository] that scans local audio files on [Dispatchers.IO],
 * projects only needed columns, caches results in-memory, and progressively emits pages when > 500 tracks.
 */
class MediaStoreAudioRepository(
    context: Context,
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : MusicRepository {

    private val appContext: Context = context.applicationContext
    private val repositoryScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val cachedTracks = MutableStateFlow<List<Track>?>(null)
    private val loadMutex = Mutex()
    private var debounceJob: Job? = null

    private fun hasAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    private val audioCollectionUri: Uri
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    private val sharedTracksFlow: Flow<List<Track>> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                debounceJob?.cancel()
                debounceJob = repositoryScope.launch {
                    delay(OBSERVER_DEBOUNCE_MS)
                    refreshCacheProgressively()
                }
            }
        }

        contentResolver.registerContentObserver(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )

        val collectorJob = launch {
            if (cachedTracks.value == null && hasAudioPermission()) {
                refreshCacheProgressively()
            }
            cachedTracks.filterNotNull().collect { tracks ->
                trySend(tracks)
            }
        }

        awaitClose {
            debounceJob?.cancel()
            collectorJob.cancel()
            contentResolver.unregisterContentObserver(observer)
        }
    }
        .onStart {
            cachedTracks.value?.let { emit(it) }
        }
        .flowOn(ioDispatcher)
        .shareIn(
            scope = repositoryScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            replay = 1
        )

    override fun observeTracks(): Flow<List<Track>> = sharedTracksFlow

    override fun invalidateCache() {
        cachedTracks.value = null
    }

    override suspend fun getAllTracks(): List<Track> {
        cachedTracks.value?.let { return it }
        return refreshCacheProgressively()
    }

    suspend fun getTracksPage(limit: Int = PAGE_SIZE, offset: Int = 0): List<Track> = withContext(ioDispatcher) {
        val safeLimit = limit.coerceAtLeast(1)
        val safeOffset = offset.coerceAtLeast(0)
        cachedTracks.value?.let { cached ->
            if (safeOffset >= cached.size) return@withContext emptyList()
            return@withContext cached.subList(safeOffset, (safeOffset + safeLimit).coerceAtMost(cached.size))
        }
        queryTracks(limit = safeLimit, offset = safeOffset)
    }

    override suspend fun getTrackById(trackId: Long): Track? {
        cachedTracks.value?.let { cached ->
            return withContext(defaultDispatcher) {
                cached.firstOrNull { it.id == trackId }
            }
        }
        return withContext(ioDispatcher) {
            queryTracks(
                extraSelection = "${MediaStore.Audio.Media._ID} = ?",
                extraSelectionArgs = arrayOf(trackId.toString()),
                limit = 1
            ).firstOrNull()
        }
    }

    override suspend fun getTracksByIds(trackIds: List<Long>): List<Track> {
        if (trackIds.isEmpty()) return emptyList()
        val tracks = getAllTracks()
        return withContext(defaultDispatcher) {
            val idSet = trackIds.toSet()
            val tracksById = tracks
                .filter { it.id in idSet }
                .associateBy { it.id }
            trackIds.mapNotNull { tracksById[it] }
        }
    }

    override suspend fun getTracksByAlbum(albumId: Long): List<Track> {
        cachedTracks.value?.let { cached ->
            return withContext(defaultDispatcher) {
                cached.filter { it.albumId == albumId }
                    .sortedWith(compareBy<Track> { it.trackNumber }.thenBy { it.title.lowercase() })
            }
        }
        return withContext(ioDispatcher) {
            queryTracks(
                extraSelection = "${MediaStore.Audio.Media.ALBUM_ID} = ?",
                extraSelectionArgs = arrayOf(albumId.toString()),
                sortOrder = "${MediaStore.Audio.Media.TRACK} ASC, ${MediaStore.Audio.Media.TITLE} ASC"
            )
        }
    }

    override suspend fun getTracksByArtist(artist: String): List<Track> {
        cachedTracks.value?.let { cached ->
            return withContext(defaultDispatcher) {
                cached.filter { it.artist == artist }
            }
        }
        return withContext(ioDispatcher) {
            queryTracks(
                extraSelection = "${MediaStore.Audio.Media.ARTIST} = ?",
                extraSelectionArgs = arrayOf(artist)
            )
        }
    }

    override suspend fun searchTracks(query: String): List<Track> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return getAllTracks()

        cachedTracks.value?.let { cached ->
            return withContext(defaultDispatcher) {
                cached.filter { track ->
                    track.title.contains(trimmed, ignoreCase = true) ||
                        track.artist.contains(trimmed, ignoreCase = true) ||
                        track.album.contains(trimmed, ignoreCase = true)
                }
            }
        }

        return withContext(ioDispatcher) {
            val pattern = "%$trimmed%"
            queryTracks(
                extraSelection = "(${MediaStore.Audio.Media.TITLE} LIKE ? OR ${MediaStore.Audio.Media.ARTIST} LIKE ? OR ${MediaStore.Audio.Media.ALBUM} LIKE ?)",
                extraSelectionArgs = arrayOf(pattern, pattern, pattern)
            )
        }
    }

    private suspend fun refreshCacheProgressively(): List<Track> = withContext(ioDispatcher) {
        loadMutex.withLock {
            if (!hasAudioPermission()) {
                return@withLock emptyList()
            }

            val accumulated = mutableListOf<Track>()
            try {
                contentResolver.query(
                    audioCollectionUri,
                    AUDIO_PROJECTION,
                    BASE_SELECTION,
                    null,
                    DEFAULT_SORT_ORDER
                )?.use { cursor ->
                    val cols = CursorColumns.from(cursor)
                    var emittedInitialPage = false
                    while (cursor.moveToNext()) {
                        accumulated += readTrack(cursor, cols)
                        if (!emittedInitialPage && accumulated.size >= PAGE_SIZE) {
                            cachedTracks.value = accumulated.toList()
                            emittedInitialPage = true
                        }
                    }
                }
            } catch (_: SecurityException) {
                return@withLock emptyList()
            }

            val finalSnapshot = accumulated.toList()
            cachedTracks.value = finalSnapshot
            finalSnapshot
        }
    }

    private fun queryTracks(
        extraSelection: String? = null,
        extraSelectionArgs: Array<String>? = null,
        sortOrder: String = DEFAULT_SORT_ORDER,
        limit: Int? = null,
        offset: Int = 0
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
                val cols = CursorColumns.from(cursor)
                if (offset > 0 && !cursor.moveToPosition(offset - 1)) {
                    return emptyList()
                }
                while (cursor.moveToNext()) {
                    tracks += readTrack(cursor, cols)
                    if (limit != null && tracks.size >= limit) break
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }

        return tracks
    }

    private class CursorColumns(
        val id: Int,
        val title: Int,
        val artist: Int,
        val album: Int,
        val albumId: Int,
        val duration: Int,
        val trackNumber: Int,
        val data: Int
    ) {
        companion object {
            fun from(cursor: android.database.Cursor): CursorColumns = CursorColumns(
                id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID),
                title = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE),
                artist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST),
                album = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM),
                albumId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID),
                duration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION),
                trackNumber = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK),
                data = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            )
        }
    }

    private fun readTrack(cursor: android.database.Cursor, cols: CursorColumns): Track {
        val id = cursor.getLong(cols.id)
        val title = cursor.getString(cols.title).orEmpty().ifBlank { UNKNOWN_TITLE }
        val artist = cursor.getString(cols.artist)
            ?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
            .formatArtists(UNKNOWN_ARTIST)
        val album = cursor.getString(cols.album)
            ?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
            ?: UNKNOWN_ALBUM
        val albumId = cursor.getLong(cols.albumId)
        val duration = cursor.getLong(cols.duration)
        val rawTrackNumber = cursor.getInt(cols.trackNumber)
        val path = if (cols.data >= 0) cursor.getString(cols.data) else null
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

        return Track(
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

    companion object {
        private const val PAGE_SIZE = 500
        private const val OBSERVER_DEBOUNCE_MS = 400L

        private val ALBUM_ART_CONTENT_URI: Uri =
            Uri.parse("content://media/external/audio/albumart")

        private const val UNKNOWN_TITLE = "Unknown Title"
        private const val UNKNOWN_ARTIST = "Unknown Artist"
        private const val UNKNOWN_ALBUM = "Unknown Album"

        private const val DEFAULT_SORT_ORDER =
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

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
