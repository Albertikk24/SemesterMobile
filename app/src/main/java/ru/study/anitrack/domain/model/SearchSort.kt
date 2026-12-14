package ru.study.anitrack.domain.model

/**
 * Варианты сортировки результатов поиска.
 *
 * [apiSort] — значение параметра sort в Kitsu API: минус перед полем
 * означает сортировку по убыванию.
 */
enum class SearchSort(val apiSort: String) {
    POPULARITY("-userCount"),
    RATING("-averageRating"),
    NEWEST("-startDate"),
    OLDEST("startDate")
}
