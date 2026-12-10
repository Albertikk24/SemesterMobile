package ru.study.anitrack.ui.screen.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject

/**
 * Поиск с debounce: пока пользователь печатает, старый запрос отменяется.
 * Отмена Job — ещё и способ не упереться в rate limit API.
 *
 * Текст запроса хранится в SavedStateHandle (переживает поворот),
 * результаты приходят из Room через Flow репозитория.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: AnimeRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val query = MutableStateFlow(savedStateHandle.get<String>(KEY_QUERY).orEmpty())
    private val isSearching = MutableStateFlow(false)
    private val hasSearched = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private var searchJob: Job? = null

    /** Результаты берём из БД, поэтому офлайн повторный запрос тоже работает. */
    private val results: Flow<List<AnimeSummary>> = query
        .debounce(DEBOUNCE_MILLIS)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { text ->
            if (text.length < MIN_QUERY_LENGTH) {
                flowOf(emptyList())
            } else {
                repository.observeSearch(text)
            }
        }

    val uiState: StateFlow<SearchUiState> = combine(
        query,
        results,
        isSearching,
        hasSearched,
        error
    ) { text, items, searching, searched, errorMessage ->
        SearchUiState(
            query = text,
            items = items,
            isSearching = searching,
            hasSearched = searched,
            error = errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SearchUiState(query = query.value)
    )

    init {
        val initial = query.value.trim()
        if (initial.length >= MIN_QUERY_LENGTH) {
            performSearch(initial, withDebounce = false)
        }
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> onQueryChanged(event.query)
            is SearchEvent.Retry -> performSearch(query.value.trim(), withDebounce = false)
            is SearchEvent.ClearQuery -> onQueryChanged("")
            is SearchEvent.ErrorShown -> error.value = null
        }
    }

    private fun onQueryChanged(text: String) {
        query.value = text
        savedStateHandle[KEY_QUERY] = text

        val trimmed = text.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) {
            searchJob?.cancel()
            isSearching.value = false
            hasSearched.value = false
            error.value = null
            return
        }
        performSearch(trimmed, withDebounce = true)
    }

    private fun performSearch(text: String, withDebounce: Boolean) {
        if (text.length < MIN_QUERY_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (withDebounce) delay(DEBOUNCE_MILLIS)
            isSearching.value = true
            val result = repository.search(text)
            isSearching.value = false
            hasSearched.value = true
            error.value = (result as? ApiResult.Error)?.message
        }
    }

    private companion object {
        const val KEY_QUERY = "search_query"
        const val MIN_QUERY_LENGTH = SearchUiState.MIN_QUERY_LENGTH
        const val DEBOUNCE_MILLIS = 300L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
