package ru.study.anitrack.ui.screen.favorites

import ru.study.anitrack.domain.model.AnimeSummary

data class FavoritesUiState(
    val items: List<AnimeSummary> = emptyList(),
    val isLoading: Boolean = true
)
