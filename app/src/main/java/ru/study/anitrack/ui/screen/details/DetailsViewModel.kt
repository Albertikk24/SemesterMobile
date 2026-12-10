package ru.study.anitrack.ui.screen.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.repository.AnimeRepository
import ru.study.anitrack.ui.navigation.DetailsRoute
import javax.inject.Inject

/**
 * animeId приходит из type-safe маршрута DetailsRoute:
 * SavedStateHandle.toRoute() разбирает аргумент без ручного Bundle.
 */
@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AnimeRepository
) : ViewModel() {

    private val animeId: String = savedStateHandle.toRoute<DetailsRoute>().animeId

    private val error = MutableStateFlow<String?>(null)
    private val hasLoaded = MutableStateFlow(false)
    private val isTranslating = MutableStateFlow(false)

    val uiState: StateFlow<DetailsUiState> = combine(
        repository.observeDetails(animeId),
        error,
        hasLoaded,
        isTranslating
    ) { details, errorMessage, loaded, translating ->
        DetailsUiState(
            details = details,
            isLoading = !loaded && details == null,
            isTranslating = translating,
            error = errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DetailsUiState()
    )

    init {
        refresh(force = false)
    }

    fun onEvent(event: DetailsEvent) {
        when (event) {
            is DetailsEvent.SetFavorite -> viewModelScope.launch {
                repository.setFavorite(animeId, event.favorite)
            }

            is DetailsEvent.Retry -> refresh(force = true)
            is DetailsEvent.ErrorShown -> error.value = null
        }
    }

    private fun refresh(force: Boolean) {
        viewModelScope.launch {
            val result = repository.refreshDetails(animeId, force)
            hasLoaded.value = true
            error.value = (result as? ApiResult.Error)?.message
            // Перевод не блокирует экран: описание уже видно на английском,
            // а русское подменится само, когда придёт из сети и сохранится в Room.
            if (result is ApiResult.Success) {
                isTranslating.value = true
                repository.ensureRussianSynopsis(animeId)
                isTranslating.value = false
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
