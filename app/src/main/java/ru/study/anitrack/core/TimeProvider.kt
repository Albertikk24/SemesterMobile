package ru.study.anitrack.core

import javax.inject.Inject

/**
 * Абстракция над системными часами.
 * Нужна, чтобы TTL-логику кэша можно было проверить в unit-тестах
 * без ожидания реального времени.
 */
fun interface TimeProvider {
    fun currentTimeMillis(): Long
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
