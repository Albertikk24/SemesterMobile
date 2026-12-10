package ru.study.anitrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Момент последней успешной синхронизации списка — для TTL. */
@Entity(tableName = "list_meta")
data class ListMetaEntity(
    @PrimaryKey val listKey: String,
    val updatedAt: Long
)
