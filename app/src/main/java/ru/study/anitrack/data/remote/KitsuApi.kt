package ru.study.anitrack.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import ru.study.anitrack.data.remote.dto.KitsuListResponse
import ru.study.anitrack.data.remote.dto.KitsuSingleResponse

/**
 * Kitsu API (JSON:API) — бесплатный, без ключа.
 * Лимиты: ~60 запросов в минуту, поэтому сеть вызывается только при
 * устаревшем кэше, а поиск отправляется с debounce.
 */
interface KitsuApi {

    /**
     * Универсальный список: используется и для подборок (sort/status),
     * и для поиска по названию (text), и для поиска по жанру (categories).
     */
    @GET("anime")
    suspend fun getAnime(
        @Query("page[limit]") limit: Int = PAGE_SIZE,
        @Query("page[offset]") offset: Int = 0,
        @Query("sort") sort: String? = null,
        @Query("filter[status]") status: String? = null,
        @Query("filter[text]") text: String? = null,
        @Query("filter[categories]") categories: String? = null,
        // Sparse fieldsets: списку не нужны описания, ответ в разы меньше.
        @Query("fields[anime]") fields: String = LIST_FIELDS
    ): KitsuListResponse

    /**
     * Детали + жанры одним запросом (include=categories).
     */
    @GET("anime/{id}")
    suspend fun getAnimeById(
        @Path("id") id: String,
        @Query("include") include: String = "categories",
        @Query("fields[anime]") fields: String = DETAILS_FIELDS
    ): KitsuSingleResponse

    companion object {
        const val PAGE_SIZE = 20

        /**
         * Поля для списков (топ, поиск). Описания здесь намеренно отсутствуют:
         * они занимают основную часть ответа, а карточке нужны только
         * название, постер, рейтинг и пара характеристик.
         */
        const val LIST_FIELDS =
            "canonicalTitle,titles,averageRating,ratingRank,episodeCount,episodeLength," +
                "status,subtype,startDate,ageRating,posterImage,youtubeVideoId,nsfw"

        /** Описание нужно только экрану деталей. */
        const val DETAILS_FIELDS = "$LIST_FIELDS,synopsis,description"
    }
}
