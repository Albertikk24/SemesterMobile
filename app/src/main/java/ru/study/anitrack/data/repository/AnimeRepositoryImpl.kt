package ru.study.anitrack.data.repository

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import ru.study.anitrack.core.ApiResult
import ru.study.anitrack.core.CachePolicy
import ru.study.anitrack.core.ErrorMapper
import ru.study.anitrack.core.TimeProvider
import ru.study.anitrack.data.local.dao.AnimeDao
import ru.study.anitrack.data.local.entity.AnimeGenreEntity
import ru.study.anitrack.data.local.entity.AnimeListEntity
import ru.study.anitrack.data.local.entity.DetailsMetaEntity
import ru.study.anitrack.data.local.entity.FavoriteEntity
import ru.study.anitrack.data.local.entity.GenreTranslationEntity
import ru.study.anitrack.data.local.entity.TranslationEntity
import ru.study.anitrack.data.local.toDetails
import ru.study.anitrack.data.local.toSummary
import ru.study.anitrack.data.remote.GenreRu
import ru.study.anitrack.data.remote.KitsuApi
import ru.study.anitrack.data.remote.TranslationApi
import ru.study.anitrack.data.remote.TranslationParser
import ru.study.anitrack.data.remote.dto.KitsuListResponse
import ru.study.anitrack.data.remote.toEntity
import ru.study.anitrack.di.IoDispatcher
import ru.study.anitrack.domain.model.AnimeDetails
import ru.study.anitrack.domain.model.AnimeSummary
import ru.study.anitrack.domain.model.SearchSort
import ru.study.anitrack.domain.model.TopFilter
import ru.study.anitrack.domain.repository.AnimeRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий — единственное место, где встречаются сеть и база.
 *
 * Ключевая идея: методы observe* отдают только Room, а refresh* пишут в Room.
 * Благодаря этому UI никогда не ждёт сеть: данные приходят из кэша сразу,
 * а обновление незаметно «доезжает» через Flow.
 */
@Singleton
class AnimeRepositoryImpl @Inject constructor(
    private val api: KitsuApi,
    private val translationApi: TranslationApi,
    private val dao: AnimeDao,
    private val timeProvider: TimeProvider,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AnimeRepository {

    override fun observeTop(filter: TopFilter): Flow<List<AnimeSummary>> =
        dao.observeList(topListKey(filter))
            .map { entities -> entities.map { it.toSummary() } }

    override suspend fun refreshTop(filter: TopFilter, force: Boolean): ApiResult<Unit> =
        withContext(ioDispatcher) {
            val listKey = topListKey(filter)
            val isFresh = !CachePolicy.isExpired(
                updatedAt = dao.getListUpdatedAt(listKey),
                now = timeProvider.currentTimeMillis(),
                ttlMillis = CachePolicy.LIST_TTL_MILLIS
            )
            if (isFresh && !force) {
                Log.d(LOG_TAG, "refreshTop: cache fresh for $listKey")
                return@withContext ApiResult.Success(Unit)
            }
            Log.d(LOG_TAG, "refreshTop: loading $listKey (force=$force)")
            loadList(listKey) {
                api.getAnime(
                    sort = if (filter == TopFilter.ALL_TIME) SORT_TOP_RATED else SORT_AIRING,
                    status = when (filter) {
                        TopFilter.ACTUAL, TopFilter.MONTH -> STATUS_CURRENT
                        TopFilter.UPCOMING -> STATUS_UPCOMING
                        TopFilter.ALL_TIME -> null
                    }
                )
            }
        }

    override fun observeSearch(query: String, sort: SearchSort): Flow<List<AnimeSummary>> =
        dao.observeList(searchListKey(query, sort))
            .map { entities -> entities.map { it.toSummary() } }

    override fun observeGenre(genreSlug: String, sort: SearchSort): Flow<List<AnimeSummary>> =
        dao.observeList(genreListKey(genreSlug, sort))
            .map { entities -> entities.map { it.toSummary() } }

    override fun observeBrowse(sort: SearchSort): Flow<List<AnimeSummary>> =
        dao.observeList(browseListKey(sort))
            .map { entities -> entities.map { it.toSummary() } }

    override suspend fun searchByGenre(
        genreSlug: String,
        sort: SearchSort,
        force: Boolean
    ): ApiResult<Unit> =
        withContext(ioDispatcher) {
            val slug = genreSlug.trim().lowercase()
            if (slug.isBlank()) return@withContext ApiResult.Success(Unit)
            val listKey = genreListKey(slug, sort)
            if (!force && isListFresh(listKey)) {
                return@withContext ApiResult.Success(Unit)
            }
            loadList(listKey) {
                api.getAnime(
                    sort = sort.apiSort,
                    categories = slug
                )
            }
        }

    override suspend fun search(
        query: String,
        sort: SearchSort,
        force: Boolean
    ): ApiResult<Unit> =
        withContext(ioDispatcher) {
            val text = query.trim()
            if (text.length < MIN_SEARCH_LENGTH) {
                return@withContext ApiResult.Success(Unit)
            }
            val listKey = searchListKey(text, sort)
            if (!force && isListFresh(listKey)) {
                return@withContext ApiResult.Success(Unit)
            }
            loadList(listKey) {
                api.getAnime(
                    sort = sort.apiSort,
                    text = text
                )
            }
        }

    override suspend fun refreshBrowse(sort: SearchSort, force: Boolean): ApiResult<Unit> =
        withContext(ioDispatcher) {
            val listKey = browseListKey(sort)
            if (!force && isListFresh(listKey)) {
                return@withContext ApiResult.Success(Unit)
            }
            loadList(listKey) { api.getAnime(sort = sort.apiSort) }
        }

    /** Кэш списка свежий — сеть можно не дёргать. */
    private suspend fun isListFresh(listKey: String): Boolean = !CachePolicy.isExpired(
        updatedAt = dao.getListUpdatedAt(listKey),
        now = timeProvider.currentTimeMillis(),
        ttlMillis = CachePolicy.LIST_TTL_MILLIS
    )

    override fun observeDetails(id: String): Flow<AnimeDetails?> = combine(
        dao.observeAnime(id),
        dao.observeGenres(id),
        dao.observeIsFavorite(id),
        dao.observeTranslation(id)
    ) { entity, genres, isFavorite, translation ->
        entity?.toDetails(
            genres = genres,
            isFavorite = isFavorite,
            synopsisTranslated = translation?.text
        )
    }

    override suspend fun refreshDetails(id: String, force: Boolean): ApiResult<Unit> =
        withContext(ioDispatcher) {
            val isFresh = !CachePolicy.isExpired(
                updatedAt = dao.getDetailsUpdatedAt(id),
                now = timeProvider.currentTimeMillis(),
                ttlMillis = CachePolicy.DETAILS_TTL_MILLIS
            )
            if (isFresh && !force) {
                return@withContext ApiResult.Success(Unit)
            }
            try {
                val response = api.getAnimeById(id)
                val now = timeProvider.currentTimeMillis()
                dao.upsertAnime(listOf(response.data.toEntity(now)))
                val categories = response.included
                    .filter { it.type == INCLUDED_CATEGORY_TYPE }
                    .map { it.attributes.slug to it.attributes.title }
                    .filter { (slug, title) -> slug.isNotBlank() && title.isNotBlank() }
                    .distinctBy { it.first }
                saveGenres(id, categories, now)
                dao.setDetailsUpdatedAt(DetailsMetaEntity(animeId = id, updatedAt = now))
                ApiResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                // Отмену корутины нельзя глотать: ViewModelScope должен корректно отменяться.
                throw cancellation
            } catch (throwable: Throwable) {
                ApiResult.Error(ErrorMapper.message(throwable), throwable)
            }
        }

    /**
     * Сохранение жанров с локализацией.
     *
     * 1. Словарь GenreRu покрывает частые категории.
     * 2. Ранее переведённые теги берутся из genre_translation.
     * 3. Остальные переводятся одним пакетным запросом и кэшируются навсегда,
     *    поэтому второй тайтл с тем же тегом сеть уже не дергает.
     */
    private suspend fun saveGenres(
        animeId: String,
        categories: List<Pair<String, String>>,
        now: Long
    ) {
        if (categories.isEmpty()) return

        val cached = dao.getGenreTranslations(categories.map { it.first })
            .associate { it.slug to it.titleRu }
        val resolved = categories.associate { (slug, title) ->
            slug to (GenreRu.lookup(title, slug) ?: cached[slug] ?: title)
        }.toMutableMap()

        dao.replaceGenres(animeId, genresOf(animeId, categories, resolved))

        val missing = categories.filter { (slug, title) ->
            GenreRu.lookup(title, slug) == null && cached[slug] == null
        }
        if (missing.isEmpty()) return

        val translated = runCatching {
            TranslationParser.parse(
                translationApi.translate(
                    text = missing.joinToString(separator = " | ") { it.second }
                )
            )
        }.getOrNull() ?: return
        val parts = translated.split("|").map { it.trim() }
        if (parts.size != missing.size) return

        val entities = missing.mapIndexed { index, (slug, fallback) ->
            GenreTranslationEntity(
                slug = slug,
                titleRu = parts[index].ifBlank { fallback },
                createdAt = now
            )
        }
        dao.upsertGenreTranslations(entities)
        entities.forEach { resolved[it.slug] = it.titleRu }
        dao.replaceGenres(animeId, genresOf(animeId, categories, resolved))
    }

    private fun genresOf(
        animeId: String,
        categories: List<Pair<String, String>>,
        titles: Map<String, String>
    ): List<AnimeGenreEntity> = categories
        .mapNotNull { (slug, _) -> titles[slug]?.let { AnimeGenreEntity(animeId, it) } }
        .filter { it.title.isNotBlank() }
        .distinctBy { it.title }

    /**
     * Перевод описания на русский «по требованию».
     *
     * Сеть дергаем только если перевода ещё нет в базе и есть исходный текст.
     * Любая ошибка перевода не должна ломать экран: остаётся английский текст.
     */
    override suspend fun ensureRussianSynopsis(id: String): Unit = withContext(ioDispatcher) {
        if (dao.getTranslation(id) != null) return@withContext
        val source = dao.getAnime(id)?.synopsis?.takeIf { it.isNotBlank() } ?: return@withContext
        runCatching {
            val translated = TranslationParser.chunks(source)
                .mapNotNull { chunk -> TranslationParser.parse(translationApi.translate(text = chunk)) }
                .joinToString(separator = " ")
                .trim()
            if (translated.isNotBlank()) {
                dao.upsertTranslation(
                    TranslationEntity(
                        animeId = id,
                        text = translated,
                        createdAt = timeProvider.currentTimeMillis()
                    )
                )
            }
        }
    }

    override fun observeFavorites(): Flow<List<AnimeSummary>> =
        dao.observeFavorites().map { entities -> entities.map { it.toSummary() } }

    override suspend fun setFavorite(id: String, favorite: Boolean) = withContext(ioDispatcher) {
        if (favorite) {
            dao.insertFavorite(FavoriteEntity(animeId = id, addedAt = timeProvider.currentTimeMillis()))
        } else {
            dao.deleteFavorite(id)
        }
    }

    /**
     * Общий сценарий «сеть -> кэш» для списков: скачали, сохранили аниме,
     * заменили состав списка одной транзакцией.
     */
    private suspend fun loadList(
        listKey: String,
        fetch: suspend () -> KitsuListResponse
    ): ApiResult<Unit> = try {
        val response = fetch()
        Log.d(LOG_TAG, "loadList($listKey): data=${response.data.size}")
        val now = timeProvider.currentTimeMillis()
        val entities = response.data
            .asSequence()
            .filterNot { it.attributes.nsfw } // Каталог без 18+ контента
            .map { it.toEntity(now) }
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .distinctBy { it.id }
            .toList()
        Log.d(LOG_TAG, "loadList($listKey): entities=${entities.size}")
        // Списковый ответ не содержит описаний: сохраняем уже загруженные,
        // чтобы обновление топа не стирало текст, открытый на экране деталей.
        val cachedSynopsis = if (entities.isEmpty()) {
            emptyMap()
        } else {
            dao.getSynopsisByIds(entities.map { it.id })
                .associate { it.id to it.synopsis }
        }
        dao.upsertAnime(
            entities.map { entity ->
                entity.copy(synopsis = cachedSynopsis[entity.id] ?: entity.synopsis)
            }
        )
        dao.replaceList(
            listKey = listKey,
            entries = entities.mapIndexed { index, entity ->
                AnimeListEntity(listKey = listKey, animeId = entity.id, position = index)
            },
            updatedAt = now
        )
        Log.d(LOG_TAG, "loadList($listKey): saved")
        ApiResult.Success(Unit)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        Log.e(LOG_TAG, "loadList($listKey) failed", throwable)
        ApiResult.Error(ErrorMapper.message(throwable), throwable)
    }

    private fun topListKey(filter: TopFilter): String = "top:${filter.name}"

    private fun searchListKey(query: String, sort: SearchSort): String =
        "search:${query.trim().lowercase()}:${sort.name.lowercase()}"

    private fun genreListKey(genreSlug: String, sort: SearchSort): String =
        "genre:${genreSlug.trim().lowercase()}:${sort.name.lowercase()}"

    private fun browseListKey(sort: SearchSort): String =
        "browse:${sort.name.lowercase()}"

    private companion object {
        const val LOG_TAG = "AniTrackRepo"
        const val MIN_SEARCH_LENGTH = 2
        const val SORT_AIRING = "-userCount"
        const val SORT_TOP_RATED = "-averageRating"
        const val STATUS_CURRENT = "current"
        const val STATUS_UPCOMING = "upcoming"
        const val INCLUDED_CATEGORY_TYPE = "categories"
    }
}
