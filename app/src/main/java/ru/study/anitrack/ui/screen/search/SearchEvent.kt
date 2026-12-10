package ru.study.anitrack.ui.screen.search

sealed interface SearchEvent {
    data class QueryChanged(val query: String) : SearchEvent
    data object Retry : SearchEvent
    data object ClearQuery : SearchEvent
    data object ErrorShown : SearchEvent
}
