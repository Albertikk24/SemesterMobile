package ru.study.anitrack.ui.screen.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject

/**
 * Избранное читается только из Room — экран работает полностью офлайн.
 * Изменения из других экранов прилетают автоматически через Flow.
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repository: AnimeRepository
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = repository.observeFavorites()
        .map { items -> FavoritesUiState(items = items, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = FavoritesUiState()
        )

    fun onEvent(event: FavoritesEvent) {
        when (event) {
            is FavoritesEvent.Remove -> viewModelScope.launch {
                repository.setFavorite(event.animeId, favorite = false)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
