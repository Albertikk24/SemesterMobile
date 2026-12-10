package ru.study.anitrack.data.remote

import ru.study.anitrack.data.local.entity.AnimeEntity
import ru.study.anitrack.data.remote.dto.KitsuAnimeDto

private val htmlTagRegex = Regex("<[^>]*>")

/**
 * DTO -> Entity. Заодно нормализует "грязные" данные API:
 * рейтинг приходит строкой в процентах, год — внутри даты,
 * описание может содержать HTML-теги.
 */
fun KitsuAnimeDto.toEntity(now: Long): AnimeEntity {
    val attrs = attributes
    return AnimeEntity(
        id = id,
        title = displayTitle(),
        imageUrl = attrs.posterImage?.small ?: attrs.posterImage?.tiny,
        largeImageUrl = attrs.posterImage?.large ?: attrs.posterImage?.original,
        synopsis = cleanSynopsis(attrs.synopsis ?: attrs.description),
        score = attrs.averageRating?.toDoubleOrNull()?.div(10.0),
        rank = attrs.ratingRank,
        episodeCount = attrs.episodeCount,
        episodeLength = attrs.episodeLength,
        status = attrs.status,
        subtype = attrs.subtype,
        year = attrs.startDate?.take(4)?.toIntOrNull(),
        ageRating = attrs.ageRating,
        trailerUrl = attrs.youtubeVideoId?.let { "https://www.youtube.com/watch?v=$it" },
        cachedAt = now
    )
}

private fun KitsuAnimeDto.displayTitle(): String = attributes.run {
    // Русское название (если Kitsu его знает) -> английское -> оригинальное.
    titles.ruRu?.takeIf { it.isNotBlank() }
        ?: titles.en?.takeIf { it.isNotBlank() }
        ?: canonicalTitle.takeIf { it.isNotBlank() }
        ?: titles.enJp.orEmpty()
}

private fun cleanSynopsis(raw: String?): String? =
    raw
        ?.replace("<br>", "\n", ignoreCase = true)
        ?.replace("<br/>", "\n", ignoreCase = true)
        ?.replace(htmlTagRegex, "")
        ?.replace("&amp;", "&")
        ?.replace("&quot;", "\"")
        ?.replace("&#039;", "'")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
