package ru.study.anitrack.ui.screen.search

import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.Genre
import ru.study.anitrack.domain.model.SearchSort

/**
 * Состояние экрана поиска.
 *
 * [showSuggestions] — пользователь ещё ничего не выбрал: показываем подсказки.
 * [selectedSort] == null значит «сортировка по умолчанию», а не «не выбрана».
 * [genresExpanded] управляет раскрывающимся списком всех жанров.
 */
data class SearchUiState(
    val query: String = "",
    val items: List<AnimeSummary> = emptyList(),
    val selectedGenre: Genre? = null,
    val selectedSort: SearchSort? = null,
    val genresExpanded: Boolean = false,
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null
) {
    /** Пустой запрос и нет фильтров — самое время показать популярные запросы. */
    val showSuggestions: Boolean
        get() = selectedGenre == null && selectedSort == null && query.isBlank()

    /** Запрос введён, но слишком короткий: подсказываем дописать. */
    val isQueryTooShort: Boolean
        get() = query.trim().isNotEmpty() && query.trim().length < MIN_QUERY_LENGTH

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
