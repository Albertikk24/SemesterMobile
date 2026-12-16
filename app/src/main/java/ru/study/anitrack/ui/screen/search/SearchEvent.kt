package ru.study.anitrack.ui.screen.search

import ru.study.anitrack.domain.model.Genre
import ru.study.anitrack.domain.model.SearchSort

sealed interface SearchEvent {
    data class QueryChanged(val query: String) : SearchEvent
    data class SelectGenre(val genre: Genre) : SearchEvent
    data class SelectSort(val sort: SearchSort) : SearchEvent
    data object ToggleGenres : SearchEvent
    data object Retry : SearchEvent
    data object ClearQuery : SearchEvent
    data object ErrorShown : SearchEvent
}
