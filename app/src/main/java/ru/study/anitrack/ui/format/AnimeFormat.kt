package ru.study.anitrack.ui.format

import java.util.Locale

/** 8.886 -> "8.9"; локаль фиксируем, чтобы разделитель был точкой. */
fun formatScore(score: Double): String = String.format(Locale.US, "%.1f", score)

/** Технические subtype Kitsu -> подписи для пользователя. */
fun subtypeLabel(subtype: String?): String? = when (subtype?.lowercase()) {
    "tv" -> "Сериал"
    "movie" -> "Фильм"
    "ova" -> "OVA"
    "ona" -> "ONA"
    "special" -> "Спешл"
    "music" -> "Клип"
    else -> subtype
}

/** Статусы Kitsu: current / finished / upcoming / tba / unreleased. */
fun statusLabel(status: String?): String? = when (status) {
    "current" -> "Выходит"
    "finished" -> "Завершён"
    "upcoming" -> "Анонс"
    "tba" -> "Дата неизвестна"
    "unreleased" -> "Не вышло"
    else -> status
}
