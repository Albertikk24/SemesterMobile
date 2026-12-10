package ru.study.anitrack.core

/**
 * Правила устаревания кэша (TTL).
 *
 * Списки аниме обновляем раз в 6 часов, детали — раз в сутки:
 * данные в каталоге меняются нечасто, а лишние запросы упираются
 * в rate limit Kitsu.
 */
object CachePolicy {

    const val LIST_TTL_MILLIS: Long = 6 * 60 * 60 * 1000L

    const val DETAILS_TTL_MILLIS: Long = 24 * 60 * 60 * 1000L

    /**
     * @param updatedAt момент последней успешной синхронизации, null — данных ещё нет.
     */
    fun isExpired(updatedAt: Long?, now: Long, ttlMillis: Long): Boolean =
        updatedAt == null || now - updatedAt > ttlMillis
}
