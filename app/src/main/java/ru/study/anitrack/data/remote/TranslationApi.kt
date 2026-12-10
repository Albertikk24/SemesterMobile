package ru.study.anitrack.data.remote

import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Публичный эндпоинт Google Translate, который использует веб-виджет.
 * Ключ не нужен, но и гарантий стабильности нет — поэтому перевод
 * кэшируется в Room, а при ошибке UI просто остаётся на английском.
 */
interface TranslationApi {

    @GET("translate_a/single")
    suspend fun translate(
        @Query("client") client: String = "gtx",
        @Query("sl") sourceLang: String = "en",
        @Query("tl") targetLang: String = "ru",
        @Query("dt") dataType: String = "t",
        @Query("q") text: String
    ): JsonElement
}
