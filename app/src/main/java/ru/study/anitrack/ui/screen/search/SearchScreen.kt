package ru.study.anitrack.ui.screen.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.study.anitrack.domain.model.Genre
import ru.study.anitrack.domain.model.GenreCatalog
import ru.study.anitrack.ui.components.AnimeList
import ru.study.anitrack.ui.components.ErrorSnackbar
import ru.study.anitrack.ui.components.ErrorState
import ru.study.anitrack.ui.components.SkeletonList

@Composable
fun SearchScreen(
    onAnimeClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        SearchHeader()
        OutlinedTextField(
            value = state.query,
            onValueChange = { viewModel.onEvent(SearchEvent.QueryChanged(it)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = {
                Text(
                    if (state.selectedGenre != null) {
                        "Название аниме (сбросит жанр)"
                    } else {
                        "Название аниме"
                    }
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty() || state.selectedGenre != null) {
                    IconButton(onClick = { viewModel.onEvent(SearchEvent.ClearQuery) }) {
                        Icon(Icons.Default.Clear, contentDescription = "Очистить")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
        )
        GenreFilterRow(
            selected = state.selectedGenre,
            onSelect = { viewModel.onEvent(SearchEvent.SelectGenre(it)) }
        )
        Box(modifier = Modifier.weight(1f)) {
            SearchContent(
                state = state,
                onAnimeClick = onAnimeClick,
                onRetry = { viewModel.onEvent(SearchEvent.Retry) },
                onSuggestionClick = { viewModel.onEvent(SearchEvent.QueryChanged(it)) }
            )
            ErrorSnackbar(
                message = state.error,
                onDismiss = { viewModel.onEvent(SearchEvent.ErrorShown) },
                onRetry = { viewModel.onEvent(SearchEvent.Retry) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun SearchHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp)
    ) {
        Text(
            text = "Поиск",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Ищите тайтлы по названию или выберите жанр",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Горизонтальный список жанров: тап по чипу запускает поиск по категории. */
@Composable
private fun GenreFilterRow(
    selected: Genre?,
    onSelect: (Genre) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Text(
            text = "Поиск по жанру",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = GenreCatalog.popular, key = { it.slug }) { genre ->
                GenreFilterChip(
                    genre = genre,
                    selected = genre.slug == selected?.slug,
                    onClick = { onSelect(genre) }
                )
            }
        }
    }
}

@Composable
private fun GenreFilterChip(
    genre: Genre,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            )
        }
    ) {
        Text(
            text = genre.title,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchContent(
    state: SearchUiState,
    onAnimeClick: (String) -> Unit,
    onRetry: () -> Unit,
    onSuggestionClick: (String) -> Unit
) {
    val error = state.error
    when {
        state.isQueryTooShort -> PopularSearches(onSuggestionClick = onSuggestionClick)

        state.isSearching && state.items.isEmpty() -> SkeletonList(count = 5)

        state.items.isEmpty() && error != null -> ErrorState(
            message = error,
            onRetry = onRetry
        )

        state.items.isEmpty() && state.hasSearched -> NoResults(
            genre = state.selectedGenre,
            onSuggestionClick = onSuggestionClick
        )

        else -> AnimeList(items = state.items, onAnimeClick = onAnimeClick)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoResults(
    genre: Genre?,
    onSuggestionClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Ничего не найдено",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (genre != null) {
                "В жанре «${genre.title}» пока нет тайтлов — попробуйте другой жанр"
            } else {
                "Попробуйте другое название или оригинальное написание"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (genre == null) {
            Spacer(Modifier.height(20.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POPULAR_TITLES.take(3).forEach { item ->
                    SuggestionChip(
                        onClick = { onSuggestionClick(item.query) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    }
}

/** Подсказки, пока запрос пустой: популярные тайтлы каталога. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopularSearches(onSuggestionClick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp)
    ) {
        Text(
            text = "Популярные запросы",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            POPULAR_TITLES.forEach { item ->
                SuggestionChip(
                    onClick = { onSuggestionClick(item.query) },
                    label = { Text(item.label) },
                    shape = RoundedCornerShape(50),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = SuggestionChipDefaults.suggestionChipBorder(
                        enabled = true,
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                    )
                )
            }
        }
    }
}

private data class PopularTitle(val label: String, val query: String)

/**
 * Каталог Kitsu англоязычный, поэтому подпись русская, а в строку
 * подставляется оригинальное название — так поиск реально находит тайтл.
 */
private val POPULAR_TITLES = listOf(
    PopularTitle("Наруто", "Naruto"),
    PopularTitle("Тетрадь смерти", "Death Note"),
    PopularTitle("Атака титанов", "Attack on Titan"),
    PopularTitle("Ван-Пис", "One Piece"),
    PopularTitle("Магическая битва", "Jujutsu Kaisen"),
    PopularTitle("Клинок, рассекающий демонов", "Demon Slayer")
)
