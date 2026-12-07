package com.mp.musicplayer.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mp.musicplayer.domain.repository.MusicRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(LibraryFilter.SONGS)
    private val hasPermission = MutableStateFlow(false)
    private val refreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<LibraryUiState> = combine(
        hasPermission,
        refreshTrigger
    ) { granted, _ -> granted }
        .flatMapLatest { granted ->
            if (!granted) {
                flowOf(LibraryUiState.Empty(permissionDenied = true))
            } else {
                combine(
                    musicRepository.observeTracks(),
                    selectedFilter
                ) { tracks, filter ->
                    if (tracks.isEmpty()) {
                        LibraryUiState.Empty(permissionDenied = false)
                    } else {
                        LibraryUiState.Success(
                            tracks = tracks,
                            selectedFilter = filter
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = LibraryUiState.Loading
        )

    fun onPermissionResult(granted: Boolean) {
        hasPermission.value = granted
        if (granted) {
            refreshTrigger.value += 1
        }
    }

    fun selectFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
    }
}
