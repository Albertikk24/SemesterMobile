package ru.study.anitrack.data.local.dao

/**
 * Строка для сохранения уже загруженного описания при обновлении списка:
 * списковый ответ больше не содержит synopsis, но затирать текст,
 * полученный на экране деталей, нельзя.
 */
data class AnimeSynopsisRow(
    val id: String,
    val synopsis: String?
)
