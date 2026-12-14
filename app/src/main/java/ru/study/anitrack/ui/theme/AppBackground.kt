package ru.study.anitrack.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Общий фон приложения: вертикальный градиент.
 * Цвета зависят от текущей темы, поэтому светлая схема не выглядит
 * как тёмное пятно, а сохраняет мягкую лавандовую дымку.
 */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val topColor = if (isDark) GradientTop else GradientTopLight
    val bottomColor = if (isDark) GradientBottom else GradientBottomLight
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to topColor,
                    0.32f to MaterialTheme.colorScheme.background,
                    1f to bottomColor
                )
            ),
        content = content
    )
}

/** Полупрозрачный скрим для текста поверх постеров. */
val PosterScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.10f),
    0.45f to Color.Black.copy(alpha = 0.30f),
    1f to Color.Black.copy(alpha = 0.92f)
)
