package ru.study.anitrack.ui.screen.details

sealed interface DetailsEvent {
    data class SetFavorite(val favorite: Boolean) : DetailsEvent
    data object Retry : DetailsEvent
    data object ErrorShown : DetailsEvent
}
