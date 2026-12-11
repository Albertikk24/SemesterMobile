package ru.study.anitrack.ui.screen.top

/** События UI. ViewModel не хранит ссылки на Composable. */
sealed interface TopEvent {
    data object Refresh : TopEvent
    data object ErrorShown : TopEvent
}
