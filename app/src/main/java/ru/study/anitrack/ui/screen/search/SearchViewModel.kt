package ru.study.anitrack.ui.screen.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.Genre
import ru.study.anitrack.domain.model.GenreCatalog
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject

/**
 * Поиск с debounce: пока пользователь печатает, старый запрос отменяется.
 * Отмена Job — ещё и способ не упереться в rate limit API.
 *
 * Экран умеет искать двумя способами: по названию и по жанру.
 * Выбор жанра отменяет текстовый запрос, а ввод текста — выбор жанра.
 *
 * Текст запроса и выбранный жанр хранятся в SavedStateHandle
 * (переживают поворот), результаты приходят из Room через Flow.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: AnimeRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val query = MutableStateFlow(savedStateHandle.get<String>(KEY_QUERY).orEmpty())

    private val selectedGenre = MutableStateFlow(
        savedStateHandle.get<String>(KEY_GENRE_SLUG)
            ?.let { GenreCatalog.bySlug(it) }
    )

    private val isSearching = MutableStateFlow(false)
    private val hasSearched = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private var searchJob: Job? = null

    /** Результаты берём из БД, поэтому офлайн повторный запрос тоже работает. */
    private val input = combine(query, selectedGenre) { text, genre -> text to genre }

    private val results: Flow<List<AnimeSummary>> = input
        .map { (text, genre) -> text.trim() to genre }
        .distinctUntilChanged()
        .flatMapLatest { (text, genre) ->
            when {
                genre != null -> repository.observeGenre(genre.slug)
                text.length >= MIN_QUERY_LENGTH -> repository.observeSearch(text)
                else -> flowOf(emptyList())
            }
        }

    val uiState: StateFlow<SearchUiState> = combine(
        input,
        results,
        isSearching,
        hasSearched,
        error
    ) { (text, genre), items, searching, searched, errorMessage ->
        SearchUiState(
            query = text,
            items = items,
            selectedGenre = genre,
            isSearching = searching,
            hasSearched = searched,
            error = errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SearchUiState(
            query = query.value,
            selectedGenre = selectedGenre.value
        )
    )

    init {
        val genre = selectedGenre.value
        val initial = query.value.trim()
        when {
            genre != null -> performGenreSearch(genre, withDebounce = false)
            initial.length >= MIN_QUERY_LENGTH -> performSearch(initial, withDebounce = false)
        }
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> onQueryChanged(event.query)
            is SearchEvent.SelectGenre -> onGenreSelected(event.genre)
            is SearchEvent.Retry -> retry()
            is SearchEvent.ClearQuery -> clear()
            is SearchEvent.ErrorShown -> error.value = null
        }
    }

    private fun onQueryChanged(text: String) {
        query.value = text
        savedStateHandle[KEY_QUERY] = text

        // Ввод названия выключает режим жанра.
        if (selectedGenre.value != null) {
            selectedGenre.value = null
            savedStateHandle.remove<String>(KEY_GENRE_SLUG)
        }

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

    private fun onGenreSelected(genre: Genre) {
        // Повторное нажатие на тот же жанр сбрасывает фильтр.
        if (selectedGenre.value?.slug == genre.slug) {
            clear()
            return
        }
        searchJob?.cancel()
        selectedGenre.value = genre
        savedStateHandle[KEY_GENRE_SLUG] = genre.slug
        query.value = ""
        savedStateHandle[KEY_QUERY] = ""
        hasSearched.value = false
        error.value = null
        performGenreSearch(genre, withDebounce = false)
    }

    private fun clear() {
        searchJob?.cancel()
        query.value = ""
        savedStateHandle[KEY_QUERY] = ""
        selectedGenre.value = null
        savedStateHandle.remove<String>(KEY_GENRE_SLUG)
        isSearching.value = false
        hasSearched.value = false
        error.value = null
    }

    private fun retry() {
        val genre = selectedGenre.value
        if (genre != null) {
            performGenreSearch(genre, withDebounce = false)
        } else {
            performSearch(query.value.trim(), withDebounce = false)
        }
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

    private fun performGenreSearch(genre: Genre, withDebounce: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (withDebounce) delay(DEBOUNCE_MILLIS)
            isSearching.value = true
            val result = repository.searchByGenre(genre.slug)
            isSearching.value = false
            hasSearched.value = true
            error.value = (result as? ApiResult.Error)?.message
        }
    }

    private companion object {
        const val KEY_QUERY = "search_query"
        const val KEY_GENRE_SLUG = "search_genre_slug"
        const val MIN_QUERY_LENGTH = SearchUiState.MIN_QUERY_LENGTH
        const val DEBOUNCE_MILLIS = 300L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
