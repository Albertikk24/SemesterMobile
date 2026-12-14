package ru.study.anitrack.ui.screen.top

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import ru.study.anitrack.ui.components.AnimePosterCard
import ru.study.anitrack.ui.components.EmptyState
import ru.study.anitrack.ui.components.ErrorSnackbar
import ru.study.anitrack.ui.components.ErrorState
import ru.study.anitrack.ui.components.SkeletonList
import ru.study.anitrack.ui.components.ThemeToggle

/**
 * Главный экран: четыре подборки, в каждой тайтлы идут слева направо.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopScreen(
    onAnimeClick: (String) -> Unit,
    viewModel: TopViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        HomeHeader()
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onEvent(TopEvent.Refresh) },
            modifier = Modifier.weight(1f)
        ) {
            HomeContent(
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
private fun HomeHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp)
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
                    imageVector = Icons.Default.Home,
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
            Spacer(Modifier.weight(1f))
            ThemeToggle()
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Аниме-каталог: подборки, поиск и избранное",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeContent(
    state: TopUiState,
    onAnimeClick: (String) -> Unit,
    onRetry: () -> Unit
) {
    val error = state.error
    when {
        state.isLoading && state.isEmpty -> SkeletonList()

        state.isEmpty && error != null -> ErrorState(
            message = error,
            onRetry = onRetry
        )

        state.isEmpty -> EmptyState(
            icon = Icons.Default.Home,
            title = "Пока пусто",
            message = "Потяните список вниз, чтобы загрузить данные"
        )

        else -> HomeSections(sections = state.sections, onAnimeClick = onAnimeClick)
    }
}

/** Вертикальный список подборок, внутри каждой — горизонтальная лента. */
@Composable
private fun HomeSections(
    sections: List<TopSection>,
    onAnimeClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        items(items = sections, key = { it.filter.name }) { section ->
            HomeSection(section = section, onAnimeClick = onAnimeClick)
        }
    }
}

@Composable
private fun HomeSection(
    section: TopSection,
    onAnimeClick: (String) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = section.filter.label(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (section.items.isNotEmpty()) {
                Text(
                    text = titlesLabel(section.items.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (section.items.isEmpty()) {
            Text(
                text = "Скоро здесь появятся тайтлы",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        } else {
            HorizontalAnimeRow(items = section.items, onAnimeClick = onAnimeClick)
        }
    }
}

@Composable
private fun HorizontalAnimeRow(
    items: List<AnimeSummary>,
    onAnimeClick: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = items, key = { it.id }) { anime ->
            AnimePosterCard(
                anime = anime,
                onClick = { onAnimeClick(anime.id) }
            )
        }
    }
}

private fun TopFilter.label(): String = when (this) {
    TopFilter.ACTUAL -> "Актуальное"
    TopFilter.ALL_TIME -> "За всё время"
    TopFilter.MONTH -> "Аниме месяца"
    TopFilter.UPCOMING -> "Анонсы"
}

private fun titlesLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    val word = when {
        mod10 == 1 && mod100 != 11 -> "тайтл"
        mod10 in 2..4 && mod100 !in 12..14 -> "тайтла"
        else -> "тайтлов"
    }
    return "$count $word"
}
