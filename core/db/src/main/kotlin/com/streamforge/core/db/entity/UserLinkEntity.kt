package com.streamforge.core.db.entity

import androidx.room.Entity

/** Link inserito dall'utente per un titolo. Per i film season ed episode valgono 0. */
@Entity(tableName = "user_links", primaryKeys = ["tmdbId", "mediaType", "season", "episode"])
data class UserLinkEntity(
    val tmdbId: Int,
    val mediaType: String,
    val season: Int,
    val episode: Int,
    val url: String,
    val format: String,
    val label: String?,
    val updatedAt: Long,
) {
    companion object {
        const val TYPE_MOVIE = "movie"
        const val TYPE_TV = "tv"
        const val FORMAT_HLS = "HLS"
        const val FORMAT_PROGRESSIVE = "MP4"
    }
}
