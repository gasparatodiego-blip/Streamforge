package com.streamforge.core.db.entity

import androidx.room.Entity

@Entity(tableName = "watch_progress", primaryKeys = ["tmdbId", "mediaType", "season", "episode"])
data class WatchProgressEntity(
    val tmdbId: Int,
    val mediaType: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val posterPath: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

