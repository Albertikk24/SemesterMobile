package ru.study.anitrack.ui.screen.top

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.TopFilter
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject

/**
 * ViewModel не знает про Retrofit и Room: только репозиторий.
 * Главный экран показывает четыре подборки, поэтому на каждую
 * подписываемся отдельно и склеиваем их в один UiState.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TopViewModel @Inject constructor(
    private val repository: AnimeRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val hasLoaded = MutableStateFlow(false)

    /** Flow из Room для каждой подборки, в порядке TopFilter.entries. */
    private val sectionFlows = TopFilter.entries.map { repository.observeTop(it) }

    private val sectionsFlow = combine(sectionFlows) { lists ->
        lists.map { it.toList() }
    }

    val uiState: StateFlow<TopUiState> = combine(
        sectionsFlow,
        isRefreshing,
        error,
        hasLoaded
    ) { lists: List<List<AnimeSummary>>, refreshing, errorMessage, loaded ->
        TopUiState(
            sections = TopFilter.entries.mapIndexed { index, filter ->
                TopSection(filter = filter, items = lists.getOrElse(index) { emptyList() })
            },
            // Скелетон только если данных действительно нет: кэш показываем сразу.
            isLoading = !loaded && lists.all { it.isEmpty() },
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
            is TopEvent.ErrorShown -> error.value = null
        }
    }

    private fun refresh(force: Boolean) {
        viewModelScope.launch {
            isRefreshing.value = true
            // Четыре подборки грузим параллельно, чтобы старт не растягивался.
            val results = TopFilter.entries
                .map { filter -> async { repository.refreshTop(filter, force) } }
                .awaitAll()
            isRefreshing.value = false
            hasLoaded.value = true
            error.value = results
                .filterIsInstance<ApiResult.Error>()
                .firstOrNull()
                ?.message
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
