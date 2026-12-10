package ru.study.anitrack.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import ru.study.anitrack.data.local.entity.AnimeEntity
import ru.study.anitrack.data.local.entity.AnimeGenreEntity
import ru.study.anitrack.data.local.entity.AnimeListEntity
import ru.study.anitrack.data.local.entity.DetailsMetaEntity
import ru.study.anitrack.data.local.entity.FavoriteEntity
import ru.study.anitrack.data.local.entity.GenreTranslationEntity
import ru.study.anitrack.data.local.entity.ListMetaEntity
import ru.study.anitrack.data.local.entity.TranslationEntity

/**
 * Все запросы к локальной базе. UI никогда не обращается сюда напрямую:
 * только через репозиторий.
 */
@Dao
interface AnimeDao {

    // ---------- Чтение ----------

    @Query(
        """
        SELECT a.* FROM anime a
        INNER JOIN anime_list l ON a.id = l.animeId
        WHERE l.listKey = :listKey
        ORDER BY l.position
        """
    )
    fun observeList(listKey: String): Flow<List<AnimeEntity>>

    @Query(
        """
        SELECT a.* FROM anime a
        INNER JOIN favorites f ON a.id = f.animeId
        ORDER BY f.addedAt DESC
        """
    )
    fun observeFavorites(): Flow<List<AnimeEntity>>

    @Query("SELECT * FROM anime WHERE id = :id")
    fun observeAnime(id: String): Flow<AnimeEntity?>

    @Query("SELECT * FROM anime WHERE id = :id")
    suspend fun getAnime(id: String): AnimeEntity?

    /** Тексты описаний из кэша: нужны, чтобы список не обнулял их. */
    @Query("SELECT id, synopsis FROM anime WHERE id IN (:ids)")
    suspend fun getSynopsisByIds(ids: List<String>): List<AnimeSynopsisRow>

    @Query("SELECT title FROM anime_genre WHERE animeId = :id ORDER BY title")
    fun observeGenres(id: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE animeId = :id)")
    fun observeIsFavorite(id: String): Flow<Boolean>

    @Query("SELECT updatedAt FROM list_meta WHERE listKey = :listKey")
    suspend fun getListUpdatedAt(listKey: String): Long?

    @Query("SELECT updatedAt FROM details_meta WHERE animeId = :id")
    suspend fun getDetailsUpdatedAt(id: String): Long?

    @Query("SELECT * FROM translation WHERE animeId = :id")
    fun observeTranslation(id: String): Flow<TranslationEntity?>

    @Query("SELECT text FROM translation WHERE animeId = :id")
    suspend fun getTranslation(id: String): String?

    @Query("SELECT * FROM genre_translation WHERE slug IN (:slugs)")
    suspend fun getGenreTranslations(slugs: List<String>): List<GenreTranslationEntity>

    // ---------- Запись ----------

    /** Кэш можно перезаписывать свободно: избранное живёт в отдельной таблице. */
    @Upsert
    suspend fun upsertAnime(entities: List<AnimeEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertListEntries(entries: List<AnimeListEntity>)

    @Query("DELETE FROM anime_list WHERE listKey = :listKey")
    suspend fun clearList(listKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setListUpdatedAt(meta: ListMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setDetailsUpdatedAt(meta: DetailsMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGenres(genres: List<AnimeGenreEntity>)

    @Upsert
    suspend fun upsertTranslation(translation: TranslationEntity)

    @Upsert
    suspend fun upsertGenreTranslations(translations: List<GenreTranslationEntity>)

    @Query("DELETE FROM anime_genre WHERE animeId = :id")
    suspend fun clearGenres(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE animeId = :id")
    suspend fun deleteFavorite(id: String)

    // ---------- Транзакции ----------

    /**
     * Атомарная замена списка: старые позиции удаляются, новые вставляются,
     * время синхронизации обновляется только вместе с данными.
     */
    @Transaction
    suspend fun replaceList(
        listKey: String,
        entries: List<AnimeListEntity>,
        updatedAt: Long
    ) {
        clearList(listKey)
        insertListEntries(entries)
        setListUpdatedAt(ListMetaEntity(listKey, updatedAt))
    }

    @Transaction
    suspend fun replaceGenres(animeId: String, genres: List<AnimeGenreEntity>) {
        clearGenres(animeId)
        insertGenres(genres)
    }
}
