package ru.study.anitrack.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.domain.model.AnimeDetails
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.SearchSort
import ru.study.anitrack.domain.model.TopFilter

/**
 * Единственный источник правды для ViewModel.
 *
 * Схема работы: UI подписан на Flow из Room, а методы refresh* идут в сеть
 * и пишут результат обратно в базу. Поэтому после перезапуска без интернета
 * экран всё равно получает данные.
 */
interface AnimeRepository {

    fun observeTop(filter: TopFilter): Flow<List<AnimeSummary>>

    suspend fun refreshTop(filter: TopFilter, force: Boolean = false): ApiResult<Unit>

    fun observeSearch(query: String, sort: SearchSort): Flow<List<AnimeSummary>>

    suspend fun search(query: String, sort: SearchSort, force: Boolean = false): ApiResult<Unit>

    /** Тайтлы выбранного жанра из кэша. */
    fun observeGenre(genreSlug: String, sort: SearchSort): Flow<List<AnimeSummary>>

    /** Загружает с Kitsu тайтлы категории (поиск по жанру). */
    suspend fun searchByGenre(
        genreSlug: String,
        sort: SearchSort,
        force: Boolean = false
    ): ApiResult<Unit>

    /** Подборка без текстового запроса и жанра — каталог с выбранной сортировкой. */
    fun observeBrowse(sort: SearchSort): Flow<List<AnimeSummary>>

    suspend fun refreshBrowse(sort: SearchSort, force: Boolean = false): ApiResult<Unit>

    fun observeDetails(id: String): Flow<AnimeDetails?>

    suspend fun refreshDetails(id: String, force: Boolean = false): ApiResult<Unit>

    /**
     * Ленивый перевод описания на русский: вызывается после загрузки деталей.
     * Результат кэшируется в Room, поэтому повторно сеть не нужна.
     */
    suspend fun ensureRussianSynopsis(id: String)

    fun observeFavorites(): Flow<List<AnimeSummary>>

    suspend fun setFavorite(id: String, favorite: Boolean)
}
