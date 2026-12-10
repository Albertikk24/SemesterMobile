package ru.study.anitrack.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe маршруты Navigation Compose (2.8+).
 * Аргумент animeId передаётся как поле @Serializable data class —
 * без ручных строковых ключей и Bundle.
 */
@Serializable
data object TopRoute

@Serializable
data object SearchRoute

@Serializable
data object FavoritesRoute

@Serializable
data class DetailsRoute(val animeId: String)
