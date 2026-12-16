package ru.study.anitrack.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.study.anitrack.R

private const val SPLASH_HOLD_MILLIS = 1_350L
private const val SPLASH_FADE_MILLIS = 420

/**
 * Загрузочный экран: яркий логотип на размытом тематическом фоне
 * (ночное небо, тории и силуэт из splash_background.xml).
 *
 * Слой рисуется поверх приложения и плавно растворяется, когда
 * [onFinished] сообщает, что можно показать основной контент.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(SPLASH_HOLD_MILLIS)
        visible = false
        delay(SPLASH_FADE_MILLIS.toLong())
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(tween(SPLASH_FADE_MILLIS))
    ) {
        SplashContent()
    }
}

@Composable
private fun SplashContent() {
    val logoScale = remember { Animatable(0.80f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07060D))
            // Поглощаем касания, чтобы они не проходили к приложению под сплэшем.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        // Размытый тематический фон: силуэт, тории и ночное небо.
        Image(
            painter = painterResource(R.drawable.splash_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(26.dp)
                .alpha(0.92f)
        )

        // Затемняющая вуаль, чтобы логотип читался на любом фоне.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xCC07060D),
                        0.45f to Color(0x5907060D),
                        0.72f to Color(0x9907060D),
                        1f to Color(0xE607060D)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppLogo(
                size = 112.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = contentAlpha.value
                }
            )
            Spacer(Modifier.height(26.dp))
            Text(
                text = "AniTrack",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFC7B6FF),
                            Color(0xFFFFFFFF),
                            Color(0xFFFF9DBB)
                        )
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "ТВОЙ АНИМЕ-КАТАЛОГ",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 3.5.sp
                ),
                color = Color(0xFFD9D2EF).copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
            )
            Spacer(Modifier.height(38.dp))
            CircularProgressIndicator(
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { alpha = contentAlpha.value },
                color = Color(0xFFB9A6FF),
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeWidth = 2.5.dp
            )
        }

        Text(
            text = "Аниме, которое хочется смотреть",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.56f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .graphicsLayer { alpha = contentAlpha.value }
        )
    }
}

/**
 * Фирменный логотип: градиентный скруглённый квадрат с белой кнопкой Play
 * и мягким цветным свечением. Используется на загрузочном экране.
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp
) {
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = size * 0.26f,
                shape = shape,
                ambientColor = Color(0xFF8B6BFF),
                spotColor = Color(0xFFFF4D8D)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF7C5CFF),
                        Color(0xFFB14DFF),
                        Color(0xFFFF4D8D)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.64f)
        )
    }
}
