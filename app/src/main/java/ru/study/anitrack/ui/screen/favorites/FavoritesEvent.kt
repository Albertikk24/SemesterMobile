package ru.study.anitrack.ui.screen.favorites

sealed interface FavoritesEvent {
    data class Remove(val animeId: String) : FavoritesEvent
}
