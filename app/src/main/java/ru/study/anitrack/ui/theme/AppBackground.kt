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

/**
 * Общий фон приложения: вертикальный градиент от фиолетового к почти чёрному.
 * Рисуется один раз под всем NavHost, поэтому экраны не создают свои фоны
 * и не мигают белым при переходах.
 */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to GradientTop,
                    0.32f to MaterialTheme.colorScheme.background,
                    1f to GradientBottom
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
