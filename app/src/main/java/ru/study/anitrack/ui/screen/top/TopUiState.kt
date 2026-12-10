package ru.study.anitrack.ui.screen.top

import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.TopFilter

/**
 * Состояние экрана «Топ». Единственный источник данных для отрисовки:
 * isLoading — первая загрузка, isRefreshing — pull-to-refresh,
 * error — текст ошибки (показывается Snackbar-ом, если данные уже есть).
 */
data class TopUiState(
    val items: List<AnimeSummary> = emptyList(),
    val filter: TopFilter = TopFilter.AIRING,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null
)
