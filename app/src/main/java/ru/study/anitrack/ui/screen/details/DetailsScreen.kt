package ru.study.anitrack.ui.screen.details

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import ru.study.anitrack.domain.model.AnimeDetails
import ru.study.anitrack.ui.components.ErrorSnackbar
import ru.study.anitrack.ui.components.ErrorState
import ru.study.anitrack.ui.components.LoadingState
import ru.study.anitrack.ui.components.ScoreBadge
import ru.study.anitrack.ui.format.statusLabel
import ru.study.anitrack.ui.format.subtypeLabel
import ru.study.anitrack.ui.theme.PosterScrim

@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    viewModel: DetailsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val details = state.details

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            details == null && state.isLoading -> LoadingState()

            details == null -> ErrorState(
                message = state.error ?: "Не удалось загрузить данные",
                onRetry = { viewModel.onEvent(DetailsEvent.Retry) }
            )

            else -> DetailsContent(
                details = details,
                isTranslating = state.isTranslating
            )
        }

        // Панель поверх постера: контент уходит под неё при прокрутке.
        DetailsTopBar(
            details = details,
            onBack = onBack,
            onToggleFavorite = {
                details?.let { viewModel.onEvent(DetailsEvent.SetFavorite(!it.isFavorite)) }
            }
        )

        ErrorSnackbar(
            message = state.error,
            onDismiss = { viewModel.onEvent(DetailsEvent.ErrorShown) },
            onRetry = { viewModel.onEvent(DetailsEvent.Retry) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun DetailsTopBar(
    details: AnimeDetails?,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                        Color.Transparent
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 6.dp)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScrimIconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = Color.White
                )
            }
            Spacer(Modifier.weight(1f))
            if (details != null) {
                ScrimIconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (details.isFavorite) {
                            Icons.Default.Favorite
                        } else {
                            Icons.Default.FavoriteBorder
                        },
                        contentDescription = if (details.isFavorite) {
                            "Убрать из избранного"
                        } else {
                            "Добавить в избранное"
                        },
                        tint = if (details.isFavorite) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            Color.White
                        }
                    )
                }
            }
        }
    }
}

/** Кнопка с тёмной подложкой: видна и на светлом, и на тёмном постере. */
@Composable
private fun ScrimIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.32f), CircleShape)
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsContent(details: AnimeDetails, isTranslating: Boolean) {
    // Простое UI-состояние: переживает поворот через rememberSaveable.
    var synopsisExpanded by rememberSaveable { mutableStateOf(false) }
    var genresExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        item { PosterHeader(details) }

        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                if (details.genres.isNotEmpty()) {
                    SectionTitle("Жанры")
                    // Показываем первые жанры, остальные раскрываются по «+N».
                    val visibleGenres = if (genresExpanded) {
                        details.genres
                    } else {
                        details.genres.take(MAX_VISIBLE_GENRES)
                    }
                    val hiddenGenres = details.genres.size - visibleGenres.size
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleGenres.forEach { genre ->
                            GenreChip(text = genre)
                        }
                        if (hiddenGenres > 0) {
                            GenreChip(
                                text = "+$hiddenGenres",
                                onClick = { genresExpanded = true }
                            )
                        } else if (genresExpanded && details.genres.size > MAX_VISIBLE_GENRES) {
                            GenreChip(
                                text = "Свернуть",
                                onClick = { genresExpanded = false }
                            )
                        }
                    }
                }

                SectionTitle("О тайтле")
                InfoCard(details)

                val synopsis = details.synopsisTranslated ?: details.synopsis
                if (!synopsis.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Описание",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (isTranslating && details.synopsisTranslated == null) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Перевод…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = synopsis,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = if (synopsisExpanded) {
                                    Int.MAX_VALUE
                                } else {
                                    COLLAPSED_SYNOPSIS_LINES
                                },
                                overflow = TextOverflow.Ellipsis
                            )
                            if (synopsis.length > EXPANDABLE_SYNOPSIS_LENGTH) {
                                TextButton(
                                    onClick = { synopsisExpanded = !synopsisExpanded },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) {
                                    Text(if (synopsisExpanded) "Свернуть" else "Подробнее")
                                    Icon(
                                        imageVector = if (synopsisExpanded) {
                                            Icons.Default.KeyboardArrowUp
                                        } else {
                                            Icons.Default.KeyboardArrowDown
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                details.trailerUrl?.let { url ->
                    val context = LocalContext.current
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { openUrl(context, url) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Смотреть трейлер")
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun PosterHeader(details: AnimeDetails) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
    ) {
        AsyncImage(
            model = details.largeImageUrl ?: details.imageUrl,
            contentDescription = details.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PosterScrim)
        )
        // Плавный переход постера в фон приложения.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp)
        ) {
            Text(
                text = details.title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                details.score?.let { score ->
                    ScoreBadge(score = score)
                    Spacer(Modifier.width(10.dp))
                }
                val meta = listOfNotNull(
                    subtypeLabel(details.subtype),
                    details.year?.toString()
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp)
    )
}

@Composable
private fun GenreChip(text: String, onClick: (() -> Unit)? = null) {
    val content: @Composable () -> Unit = {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
    val shape = RoundedCornerShape(50)
    val color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f)
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = color) {
            content()
        }
    } else {
        Surface(shape = shape, color = color) {
            content()
        }
    }
}

@Composable
private fun InfoCard(details: AnimeDetails) {
    val rows = listOfNotNull(
        details.episodeCount?.let { count ->
            "Эпизоды" to (details.episodeLength?.let { length -> "$count × $length мин" }
                ?: count.toString())
        },
        statusLabel(details.status)?.let { "Статус" to it },
        details.year?.let { "Год" to it.toString() },
        details.ageRating?.let { "Возрастной рейтинг" to it },
        details.rank?.let { "Место в топе" to "#$it" }
    )
    if (rows.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                    )
                }
                InfoRow(label = label, value = value)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private const val EXPANDABLE_SYNOPSIS_LENGTH = 180
private const val COLLAPSED_SYNOPSIS_LINES = 4
private const val MAX_VISIBLE_GENRES = 8
