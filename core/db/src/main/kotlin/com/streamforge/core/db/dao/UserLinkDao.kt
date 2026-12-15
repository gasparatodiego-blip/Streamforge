package com.streamforge.core.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.streamforge.core.db.entity.UserLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserLinkDao {
    @Upsert
    suspend fun upsert(link: UserLinkEntity)

    @Query(
        "SELECT * FROM user_links WHERE tmdbId = :tmdbId AND mediaType = :mediaType " +
            "AND season = :season AND episode = :episode",
    )
    suspend fun get(tmdbId: Int, mediaType: String, season: Int, episode: Int): UserLinkEntity?

    @Query("SELECT * FROM user_links WHERE tmdbId = :tmdbId AND mediaType = :mediaType")
    fun observeForTitle(tmdbId: Int, mediaType: String): Flow<List<UserLinkEntity>>

    @Query(
        "DELETE FROM user_links WHERE tmdbId = :tmdbId AND mediaType = :mediaType " +
            "AND season = :season AND episode = :episode",
    )
    suspend fun delete(tmdbId: Int, mediaType: String, season: Int, episode: Int)
}
