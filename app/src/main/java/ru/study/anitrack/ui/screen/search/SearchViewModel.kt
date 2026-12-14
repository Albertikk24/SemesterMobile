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
import ru.study.anitrack.domain.model.SearchSort
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject

/**
 * Поиск с debounce: пока пользователь печатает, старый запрос отменяется.
 * Отмена Job — ещё и способ не упереться в rate limit API.
 *
 * Экран умеет искать тремя способами: по названию, по жанру и просто
 * просматривать каталог с выбранной сортировкой. Текст запроса, жанр
 * и сортировка хранятся в SavedStateHandle и переживают поворот экрана.
 * Результаты приходят из Room через Flow, поэтому кэш виден сразу.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: AnimeRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private data class SearchInput(
        val text: String,
        val genre: Genre?,
        val sort: SearchSort?
    )

    private val query = MutableStateFlow(savedStateHandle.get<String>(KEY_QUERY).orEmpty())

    private val selectedGenre = MutableStateFlow(
        savedStateHandle.get<String>(KEY_GENRE_SLUG)
            ?.let { GenreCatalog.bySlug(it) }
    )

    private val selectedSort = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SORT)
            ?.let { name -> SearchSort.entries.firstOrNull { it.name == name } }
    )

    private val genresExpanded = MutableStateFlow(false)

    private val isSearching = MutableStateFlow(false)
    private val hasSearched = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private var searchJob: Job? = null

    /** Комбинируем три источника фильтров в один снимок. */
    private val input: Flow<SearchInput> = combine(query, selectedGenre, selectedSort) { text, genre, sort ->
        SearchInput(text = text, genre = genre, sort = sort)
    }

    /**
     * Результаты берём из БД по ключу, в который входит и сортировка.
     * Пустой запрос без жанра и сортировки — это ещё не поиск (подсказки).
     */
    private val results: Flow<List<AnimeSummary>> = input
        .map { current -> current.copy(text = current.text.trim()) }
        .distinctUntilChanged()
        .flatMapLatest { current ->
            val sort = current.sort ?: SearchSort.POPULARITY
            when {
                current.genre != null -> repository.observeGenre(current.genre.slug, sort)
                current.text.length >= MIN_QUERY_LENGTH -> repository.observeSearch(current.text, sort)
                current.text.isNotEmpty() -> flowOf(emptyList())
                current.sort != null -> repository.observeBrowse(current.sort)
                else -> flowOf(emptyList())
            }
        }

    private val baseState: Flow<SearchUiState> = combine(
        input,
        results,
        isSearching,
        hasSearched,
        error
    ) { current, items, searching, searched, errorMessage ->
        SearchUiState(
            query = current.text,
            items = items,
            selectedGenre = current.genre,
            selectedSort = current.sort,
            isSearching = searching,
            hasSearched = searched,
            error = errorMessage
        )
    }

    val uiState: StateFlow<SearchUiState> = baseState
        .combine(genresExpanded) { state, expanded -> state.copy(genresExpanded = expanded) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SearchUiState(
                query = query.value,
                selectedGenre = selectedGenre.value,
                selectedSort = selectedSort.value
            )
        )

    init {
        val genre = selectedGenre.value
        val sort = selectedSort.value
        val initial = query.value.trim()
        when {
            genre != null -> performGenreSearch(genre, sort ?: SearchSort.POPULARITY)
            initial.length >= MIN_QUERY_LENGTH -> performSearch(initial, sort ?: SearchSort.POPULARITY)
            sort != null -> performBrowse(sort)
        }
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> onQueryChanged(event.query)
            is SearchEvent.SelectGenre -> onGenreSelected(event.genre)
            is SearchEvent.SelectSort -> onSortSelected(event.sort)
            SearchEvent.ToggleGenres -> genresExpanded.value = !genresExpanded.value
            SearchEvent.Retry -> retry()
            SearchEvent.ClearQuery -> clear()
            SearchEvent.ErrorShown -> error.value = null
        }
    }

    private fun onQueryChanged(text: String) {
        query.value = text
        savedStateHandle[KEY_QUERY] = text

        // Ввод названия выключает режим жанра, но сортировка сохраняется.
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
        performSearch(trimmed, selectedSort.value ?: SearchSort.POPULARITY, withDebounce = true)
    }

    private fun onGenreSelected(genre: Genre) {
        // Повторное нажатие на тот же жанр сбрасывает фильтр.
        if (selectedGenre.value?.slug == genre.slug) {
            selectedGenre.value = null
            savedStateHandle.remove<String>(KEY_GENRE_SLUG)
            searchJob?.cancel()
            error.value = null
            hasSearched.value = false
            val sort = selectedSort.value
            if (sort != null) {
                performBrowse(sort)
            } else {
                isSearching.value = false
            }
            return
        }
        searchJob?.cancel()
        selectedGenre.value = genre
        savedStateHandle[KEY_GENRE_SLUG] = genre.slug
        query.value = ""
        savedStateHandle[KEY_QUERY] = ""
        hasSearched.value = false
        error.value = null
        performGenreSearch(genre, selectedSort.value ?: SearchSort.POPULARITY)
    }

    private fun onSortSelected(sort: SearchSort) {
        // Тап по уже выбранной сортировке возвращает сортировку по умолчанию.
        val next = if (selectedSort.value == sort) null else sort
        selectedSort.value = next
        if (next == null) {
            savedStateHandle.remove<String>(KEY_SORT)
        } else {
            savedStateHandle[KEY_SORT] = next.name
        }
        searchJob?.cancel()
        error.value = null

        val genre = selectedGenre.value
        val text = query.value.trim()
        when {
            genre != null -> performGenreSearch(genre, next ?: SearchSort.POPULARITY)
            text.length >= MIN_QUERY_LENGTH -> performSearch(text, next ?: SearchSort.POPULARITY)
            next != null -> performBrowse(next)
            else -> {
                isSearching.value = false
                hasSearched.value = false
            }
        }
    }

    private fun clear() {
        searchJob?.cancel()
        query.value = ""
        savedStateHandle[KEY_QUERY] = ""
        selectedGenre.value = null
        savedStateHandle.remove<String>(KEY_GENRE_SLUG)
        selectedSort.value = null
        savedStateHandle.remove<String>(KEY_SORT)
        isSearching.value = false
        hasSearched.value = false
        error.value = null
    }

    private fun retry() {
        val genre = selectedGenre.value
        val sort = selectedSort.value
        val text = query.value.trim()
        when {
            genre != null -> performGenreSearch(genre, sort ?: SearchSort.POPULARITY, force = true)
            text.length >= MIN_QUERY_LENGTH -> performSearch(
                text,
                sort ?: SearchSort.POPULARITY,
                force = true
            )
            sort != null -> performBrowse(sort, force = true)
        }
    }

    private fun performSearch(
        text: String,
        sort: SearchSort,
        withDebounce: Boolean = false,
        force: Boolean = false
    ) {
        if (text.length < MIN_QUERY_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            isSearching.value = true
            hasSearched.value = false
            if (withDebounce) delay(DEBOUNCE_MILLIS)
            val result = repository.search(text, sort, force)
            isSearching.value = false
            hasSearched.value = true
            error.value = (result as? ApiResult.Error)?.message
        }
    }

    private fun performGenreSearch(
        genre: Genre,
        sort: SearchSort,
        withDebounce: Boolean = false,
        force: Boolean = false
    ) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            isSearching.value = true
            hasSearched.value = false
            if (withDebounce) delay(DEBOUNCE_MILLIS)
            val result = repository.searchByGenre(genre.slug, sort, force)
            isSearching.value = false
            hasSearched.value = true
            error.value = (result as? ApiResult.Error)?.message
        }
    }

    private fun performBrowse(sort: SearchSort, withDebounce: Boolean = false, force: Boolean = false) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            isSearching.value = true
            hasSearched.value = false
            if (withDebounce) delay(DEBOUNCE_MILLIS)
            val result = repository.refreshBrowse(sort, force)
            isSearching.value = false
            hasSearched.value = true
            error.value = (result as? ApiResult.Error)?.message
        }
    }

    private companion object {
        const val KEY_QUERY = "search_query"
        const val KEY_GENRE_SLUG = "search_genre_slug"
        const val KEY_SORT = "search_sort"
        const val MIN_QUERY_LENGTH = SearchUiState.MIN_QUERY_LENGTH
        const val DEBOUNCE_MILLIS = 300L
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
