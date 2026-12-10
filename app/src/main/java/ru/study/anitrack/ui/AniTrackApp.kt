package ru.study.anitrack.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import ru.study.anitrack.ui.navigation.AnimeNavHost

/** Корневой composable приложения. */
@Composable
fun AniTrackApp() {
    // Фон рисует AppBackground, а не Surface, поэтому цвет текста по умолчанию
    // задаём явно — иначе Text без color становится чёрным на тёмном фоне.
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        AnimeNavHost()
    }
}
