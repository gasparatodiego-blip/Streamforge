package com.streamforge.core.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.streamforge.core.db.entity.WatchProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchProgressDao {
    @Upsert
    suspend fun upsert(entity: WatchProgressEntity)

    @Query(
        "SELECT * FROM watch_progress WHERE tmdbId = :tmdbId AND mediaType = :mediaType " +
            "AND season = :season AND episode = :episode",
    )
    fun observe(tmdbId: Int, mediaType: String, season: Int, episode: Int): Flow<WatchProgressEntity?>

    @Query(
        "SELECT * FROM watch_progress WHERE durationMs > 0 AND positionMs < durationMs * 0.92 " +
            "ORDER BY updatedAt DESC LIMIT :limit",
    )
    fun observeContinueWatching(limit: Int): Flow<List<WatchProgressEntity>>

    @Query("DELETE FROM watch_progress WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    suspend fun deleteTitle(tmdbId: Int, mediaType: String)
}

