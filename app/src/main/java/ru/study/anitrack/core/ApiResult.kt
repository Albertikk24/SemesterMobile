package ru.study.anitrack.core

/**
 * Единый тип результата для слоя данных.
 * Позволяет ViewModel обрабатывать успех и ошибку без try/catch
 * и не знать, откуда пришла ошибка (сеть, БД, парсинг).
 */
sealed interface ApiResult<out T> {

    data class Success<T>(val data: T) : ApiResult<T>

    data class Error(
        val message: String,
        val cause: Throwable? = null
    ) : ApiResult<Nothing>
}
