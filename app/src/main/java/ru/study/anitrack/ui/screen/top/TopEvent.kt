package ru.study.anitrack.ui.screen.top

import ru.study.anitrack.domain.model.TopFilter

/** События UI. ViewModel не хранит ссылки на Composable. */
sealed interface TopEvent {
    data object Refresh : TopEvent
    data class SelectFilter(val filter: TopFilter) : TopEvent
    data object ErrorShown : TopEvent
}
