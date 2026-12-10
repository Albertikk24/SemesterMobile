package ru.study.anitrack.ui.screen.top

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.TopFilter
import ru.study.anitrack.ui.components.AnimeCard
import ru.study.anitrack.ui.components.EmptyState
import ru.study.anitrack.ui.components.ErrorSnackbar
import ru.study.anitrack.ui.components.ErrorState
import ru.study.anitrack.ui.components.FeaturedAnimeCard
import ru.study.anitrack.ui.components.SkeletonList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopScreen(
    onAnimeClick: (String) -> Unit,
    viewModel: TopViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        TopHeader()
        TopFilterRow(
            selected = state.filter,
            onSelect = { viewModel.onEvent(TopEvent.SelectFilter(it)) }
        )
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(TopEvent.Refresh) },
            modifier = Modifier.weight(1f)
        ) {
            TopContent(
                state = state,
                onAnimeClick = onAnimeClick,
                onRetry = { viewModel.onEvent(TopEvent.Refresh) }
            )
            ErrorSnackbar(
                message = state.error,
                onDismiss = { viewModel.onEvent(TopEvent.ErrorShown) },
                onRetry = { viewModel.onEvent(TopEvent.Refresh) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

/** Кастомная шапка вместо TopAppBar: логотип-градиент и подпись. */
@Composable
private fun TopHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "AniTrack",
                style = MaterialTheme.typography.headlineMedium.copy(
                    brush = Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Аниме-каталог: топ, поиск и избранное",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TopContent(
    state: TopUiState,
    onAnimeClick: (String) -> Unit,
    onRetry: () -> Unit
) {
    val error = state.error
    when {
        state.isLoading && state.items.isEmpty() -> SkeletonList()

        state.items.isEmpty() && error != null -> ErrorState(
            message = error,
            onRetry = onRetry
        )

        state.items.isEmpty() -> EmptyState(
            icon = Icons.Default.Star,
            title = "Пока пусто",
            message = "Потяните список вниз, чтобы загрузить данные"
        )

        else -> TopList(items = state.items, onAnimeClick = onAnimeClick)
    }
}

/** Первое место — баннер, остальные — обычные карточки. */
@Composable
private fun TopList(
    items: List<AnimeSummary>,
    onAnimeClick: (String) -> Unit
) {
    val hero = items.first()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hero-${hero.id}") {
            FeaturedAnimeCard(
                anime = hero,
                position = 1,
                onClick = { onAnimeClick(hero.id) }
            )
        }
        items(items = items.drop(1), key = { it.id }) { anime ->
            AnimeCard(anime = anime, onClick = { onAnimeClick(anime.id) })
        }
    }
}

@Composable
private fun TopFilterRow(
    selected: TopFilter,
    onSelect: (TopFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TopFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            Surface(
                onClick = { onSelect(filter) },
                shape = RoundedCornerShape(50),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                border = if (isSelected) {
                    null
                } else {
                    BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                }
            ) {
                Text(
                    text = filter.label(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun TopFilter.label(): String = when (this) {
    TopFilter.AIRING -> "Сейчас выходит"
    TopFilter.ALL_TIME -> "За всё время"
}
