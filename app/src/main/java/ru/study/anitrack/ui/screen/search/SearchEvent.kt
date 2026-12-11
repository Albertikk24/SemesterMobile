package ru.study.anitrack.ui.screen.search

import ru.study.anitrack.domain.model.Genre

sealed interface SearchEvent {
    data class QueryChanged(val query: String) : SearchEvent
    data class SelectGenre(val genre: Genre) : SearchEvent
    data object Retry : SearchEvent
    data object ClearQuery : SearchEvent
    data object ErrorShown : SearchEvent
}
