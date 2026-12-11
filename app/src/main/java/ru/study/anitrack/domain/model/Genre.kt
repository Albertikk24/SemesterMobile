package ru.study.anitrack.domain.model

/**
 * Жанр для поиска. slug — идентификатор категории в Kitsu,
 * title — подпись для пользователя.
 */
data class Genre(
    val slug: String,
    val title: String
)

/**
 * Курируемый список жанров для экрана поиска.
 * Слаги совпадают с категориями Kitsu (filter[categories]).
 */
object GenreCatalog {

    val popular: List<Genre> = listOf(
        Genre("action", "Экшен"),
        Genre("adventure", "Приключения"),
        Genre("comedy", "Комедия"),
        Genre("drama", "Драма"),
        Genre("fantasy", "Фэнтези"),
        Genre("romance", "Романтика"),
        Genre("sci-fi", "Фантастика"),
        Genre("slice-of-life", "Повседневность"),
        Genre("mystery", "Детектив"),
        Genre("supernatural", "Сверхъестественное"),
        Genre("thriller", "Триллер"),
        Genre("horror", "Ужасы"),
        Genre("sports", "Спорт"),
        Genre("mecha", "Меха"),
        Genre("music", "Музыка"),
        Genre("school", "Школа"),
        Genre("shounen", "Сёнэн"),
        Genre("seinen", "Сэйнэн"),
        Genre("historical", "Историческое"),
        Genre("psychological", "Психологическое"),
        Genre("martial-arts", "Боевые искусства"),
        Genre("magic", "Магия"),
        Genre("military", "Военное"),
        Genre("space", "Космос"),
        Genre("game", "Игры"),
        Genre("harem", "Гарем"),
        Genre("demons", "Демоны"),
        Genre("vampire", "Вампиры"),
        Genre("samurai", "Самураи"),
        Genre("isekai", "Исекай")
    )

    fun bySlug(slug: String): Genre? = popular.firstOrNull { it.slug == slug }
}
