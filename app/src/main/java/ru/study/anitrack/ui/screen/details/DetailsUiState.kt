package ru.study.anitrack.ui.screen.details

import ru.study.anitrack.domain.model.AnimeDetails

data class DetailsUiState(
    val details: AnimeDetails? = null,
    val isLoading: Boolean = true,
    val isTranslating: Boolean = false,
    val error: String? = null
)
