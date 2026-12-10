package ru.study.anitrack.ui.screen.top

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.TopFilter
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject

/**
 * ViewModel не знает про Retrofit и Room: только репозиторий.
 * Его задача — склеить несколько потоков в один UiState и обработать события.
 *
 * Фильтр хранится в SavedStateHandle, поэтому переживает и поворот экрана,
 * и восстановление процесса.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TopViewModel @Inject constructor(
    private val repository: AnimeRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val filter: StateFlow<TopFilter> =
        savedStateHandle.getStateFlow(KEY_FILTER, TopFilter.AIRING)

    private val isRefreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val hasLoaded = MutableStateFlow(false)

    val uiState: StateFlow<TopUiState> = combine(
        filter.flatMapLatest { repository.observeTop(it) },
        filter,
        isRefreshing,
        error,
        hasLoaded
    ) { items, currentFilter, refreshing, errorMessage, loaded ->
        TopUiState(
            items = items,
            filter = currentFilter,
            // Скелетон только если данных действительно нет: кэш показываем сразу.
            isLoading = !loaded && items.isEmpty(),
            isRefreshing = refreshing,
            error = errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TopUiState()
    )

    init {
        refresh(force = false)
    }

    fun onEvent(event: TopEvent) {
        when (event) {
            is TopEvent.Refresh -> refresh(force = true)
            is TopEvent.SelectFilter -> selectFilter(event.filter)
            is TopEvent.ErrorShown -> error.value = null
        }
    }

    private fun selectFilter(newFilter: TopFilter) {
        if (newFilter == filter.value) return
        savedStateHandle[KEY_FILTER] = newFilter
        hasLoaded.value = false
        error.value = null
        refresh(force = false)
    }

    private fun refresh(force: Boolean) {
        viewModelScope.launch {
            isRefreshing.value = true
            val result = repository.refreshTop(filter.value, force)
            isRefreshing.value = false
            hasLoaded.value = true
            error.value = (result as? ApiResult.Error)?.message
        }
    }

    private companion object {
        const val KEY_FILTER = "top_filter"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
