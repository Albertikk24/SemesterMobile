package ru.study.anitrack.core

import retrofit2.HttpException
import java.io.IOException

/**
 * Превращает технические исключения в понятные пользователю сообщения.
 * В UI попадает только текст, исключение остаётся в ApiResult.Error для логов.
 */
object ErrorMapper {

    fun message(throwable: Throwable): String = when {
        throwable is IOException -> "Нет подключения к интернету"
        throwable is HttpException && throwable.code() == 429 ->
            "Слишком много запросов. Попробуйте через минуту"
        throwable is HttpException && throwable.code() == 404 -> "Данные не найдены"
        throwable is HttpException && throwable.code() in 500..599 ->
            "Сервер временно недоступен. Попробуйте позже"
        else -> "Не удалось загрузить данные"
    }
}
