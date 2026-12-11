package ru.study.anitrack.ui.screen.top

import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.TopFilter

/** Одна подборка главного экрана: заголовок и горизонтальный список тайтлов. */
data class TopSection(
    val filter: TopFilter,
    val items: List<AnimeSummary> = emptyList()
)

/**
 * Состояние главного экрана: четыре подборки, загруженные параллельно.
 * isLoading — первая загрузка, isRefreshing — pull-to-refresh,
 * error — текст ошибки (показывается Snackbar-ом, если данные уже есть).
 */
data class TopUiState(
    val sections: List<TopSection> = TopFilter.entries.map { TopSection(it) },
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null
) {
    /** Нет ни одного тайтла во всех подборках — показываем экран ошибки/пустоты. */
    val isEmpty: Boolean get() = sections.all { it.items.isEmpty() }
}
