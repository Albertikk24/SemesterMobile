package ru.study.anitrack.data.local

import ru.study.anitrack.data.local.entity.AnimeEntity
import ru.study.anitrack.domain.model.AnimeDetails
import ru.study.anitrack.domain.model.AnimeSummary

/** Entity -> доменная модель. Превращает слой хранения в модели для UI. */
fun AnimeEntity.toSummary(): AnimeSummary = AnimeSummary(
    id = id,
    title = title,
    imageUrl = imageUrl,
    score = score,
    year = year,
    subtype = subtype,
    episodeCount = episodeCount,
    largeImageUrl = largeImageUrl
)

fun AnimeEntity.toDetails(
    genres: List<String>,
    isFavorite: Boolean,
    synopsisTranslated: String? = null
): AnimeDetails = AnimeDetails(
    id = id,
    title = title,
    imageUrl = imageUrl,
    largeImageUrl = largeImageUrl,
    synopsis = synopsis,
    synopsisTranslated = synopsisTranslated,
    score = score,
    rank = rank,
    episodeCount = episodeCount,
    episodeLength = episodeLength,
    status = status,
    subtype = subtype,
    year = year,
    ageRating = ageRating,
    genres = genres,
    trailerUrl = trailerUrl,
    isFavorite = isFavorite
)
