package ru.study.anitrack.ui.screen.search

import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.Genre

/**
 * Состояние экрана поиска.
 * hasSearched нужен, чтобы отличить «ещё не искали» от «ничего не нашли».
 * selectedGenre != null — активен режим поиска по жанру.
 */
data class SearchUiState(
    val query: String = "",
    val items: List<AnimeSummary> = emptyList(),
    val selectedGenre: Genre? = null,
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null
) {
    /** Минимум 2 символа — иначе Kitsu вернёт слишком много мусора. */
    val isQueryTooShort: Boolean
        get() = selectedGenre == null && query.trim().length < MIN_QUERY_LENGTH

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
