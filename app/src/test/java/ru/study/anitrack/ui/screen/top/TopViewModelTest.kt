package ru.study.anitrack.ui.screen.top

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.AnimeDetails
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.SearchSort
import ru.study.anitrack.domain.model.TopFilter
import ru.study.anitrack.domain.repository.AnimeRepository

/**
 * ViewModel собирается вручную с фейковым репозиторием — это и есть
 * смысл DI: зависимости подменяются без Hilt и Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TopViewModelTest {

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
    fun `items from repository are exposed in ui state`() = runTest(testDispatcher) {
        val viewModel = TopViewModel(
            repository = FakeAnimeRepository()
        )

        // stateIn(WhileSubscribed) начинает работать только при подписке.
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.sections.size)
        assertEquals(2, state.sections.first { it.filter == TopFilter.ACTUAL }.items.size)
        assertFalse(state.isLoading)
        assertNull(state.error)

        collectJob.cancel()
    }
}

private class FakeAnimeRepository : AnimeRepository {

    private val topItems = MutableStateFlow(
        listOf(
            AnimeSummary(
                id = "1",
                title = "Frieren",
                imageUrl = null,
                score = 8.9,
                year = 2023,
                subtype = "TV",
                episodeCount = 28
            ),
            AnimeSummary(
                id = "2",
                title = "One Piece",
                imageUrl = null,
                score = 8.4,
                year = 1999,
                subtype = "TV",
                episodeCount = null
            )
        )
    )

    override fun observeTop(filter: TopFilter): Flow<List<AnimeSummary>> = topItems

    override suspend fun refreshTop(filter: TopFilter, force: Boolean): ApiResult<Unit> =
        ApiResult.Success(Unit)

    override fun observeSearch(query: String, sort: SearchSort): Flow<List<AnimeSummary>> =
        flowOf(emptyList())

    override suspend fun search(query: String, sort: SearchSort, force: Boolean): ApiResult<Unit> =
        ApiResult.Success(Unit)

    override fun observeGenre(genreSlug: String, sort: SearchSort): Flow<List<AnimeSummary>> =
        flowOf(emptyList())

    override suspend fun searchByGenre(
        genreSlug: String,
        sort: SearchSort,
        force: Boolean
    ): ApiResult<Unit> = ApiResult.Success(Unit)

    override fun observeBrowse(sort: SearchSort): Flow<List<AnimeSummary>> = flowOf(emptyList())

    override suspend fun refreshBrowse(sort: SearchSort, force: Boolean): ApiResult<Unit> =
        ApiResult.Success(Unit)

    override fun observeDetails(id: String): Flow<AnimeDetails?> = flowOf(null)

    override suspend fun refreshDetails(id: String, force: Boolean): ApiResult<Unit> =
        ApiResult.Success(Unit)

    override suspend fun ensureRussianSynopsis(id: String) = Unit

    override fun observeFavorites(): Flow<List<AnimeSummary>> = flowOf(emptyList())

    override suspend fun setFavorite(id: String, favorite: Boolean) = Unit
}
