package ru.study.anitrack.ui.screen.search

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.AnimeDetails
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.SearchSort
import ru.study.anitrack.domain.model.TopFilter
import ru.study.anitrack.domain.repository.AnimeRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `sort builds browse list and is applied to text search`() = runTest(testDispatcher) {
        val repository = FakeSearchRepository()
        val viewModel = SearchViewModel(repository, SavedStateHandle())
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        viewModel.onEvent(SearchEvent.SelectSort(SearchSort.RATING))
        advanceUntilIdle()

        assertEquals(SearchSort.RATING, viewModel.uiState.value.selectedSort)
        assertEquals(listOf(SearchSort.RATING), repository.browseCalls)

        viewModel.onEvent(SearchEvent.QueryChanged("naruto"))
        advanceUntilIdle()

        assertEquals("naruto", repository.searchCalls.last().first)
        assertEquals(SearchSort.RATING, repository.searchCalls.last().second)

        collectJob.cancel()
    }

    @Test
    fun `genre selection keeps sort and toggling genres changes visibility`() =
        runTest(testDispatcher) {
            val repository = FakeSearchRepository()
            val viewModel = SearchViewModel(repository, SavedStateHandle())
            val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect { }
            }
            advanceUntilIdle()

            viewModel.onEvent(SearchEvent.ToggleGenres)
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.genresExpanded)

            viewModel.onEvent(SearchEvent.SelectSort(SearchSort.NEWEST))
            advanceUntilIdle()
            val genre = ru.study.anitrack.domain.model.GenreCatalog.popular.first()
            viewModel.onEvent(SearchEvent.SelectGenre(genre))
            advanceUntilIdle()

            assertEquals(genre.slug, repository.genreCalls.last().first)
            assertEquals(SearchSort.NEWEST, repository.genreCalls.last().second)
            assertEquals(genre, viewModel.uiState.value.selectedGenre)

            // Повторный тап по жанру сбрасывает его и возвращает каталог с сортировкой.
            viewModel.onEvent(SearchEvent.SelectGenre(genre))
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.selectedGenre)
            assertEquals(SearchSort.NEWEST, repository.browseCalls.last())

            collectJob.cancel()
        }
}

private class FakeSearchRepository : AnimeRepository {

    val browseCalls = mutableListOf<SearchSort>()
    val searchCalls = mutableListOf<Pair<String, SearchSort>>()
    val genreCalls = mutableListOf<Pair<String, SearchSort>>()

    override fun observeTop(filter: TopFilter): Flow<List<AnimeSummary>> = flowOf(emptyList())

    override suspend fun refreshTop(filter: TopFilter, force: Boolean): ApiResult<Unit> =
        ApiResult.Success(Unit)

    override fun observeSearch(query: String, sort: SearchSort): Flow<List<AnimeSummary>> =
        flowOf(emptyList())

    override suspend fun search(query: String, sort: SearchSort, force: Boolean): ApiResult<Unit> {
        searchCalls += query to sort
        return ApiResult.Success(Unit)
    }

    override fun observeGenre(genreSlug: String, sort: SearchSort): Flow<List<AnimeSummary>> =
        flowOf(emptyList())

    override suspend fun searchByGenre(
        genreSlug: String,
        sort: SearchSort,
        force: Boolean
    ): ApiResult<Unit> {
        genreCalls += genreSlug to sort
        return ApiResult.Success(Unit)
    }

    override fun observeBrowse(sort: SearchSort): Flow<List<AnimeSummary>> = flowOf(emptyList())

    override suspend fun refreshBrowse(sort: SearchSort, force: Boolean): ApiResult<Unit> {
        browseCalls += sort
        return ApiResult.Success(Unit)
    }

    override fun observeDetails(id: String): Flow<AnimeDetails?> = flowOf(null)

    override suspend fun refreshDetails(id: String, force: Boolean): ApiResult<Unit> =
        ApiResult.Success(Unit)

    override suspend fun ensureRussianSynopsis(id: String) = Unit

    override fun observeFavorites(): Flow<List<AnimeSummary>> = flowOf(emptyList())

    override suspend fun setFavorite(id: String, favorite: Boolean) = Unit
}
