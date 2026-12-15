package com.streamforge.provider.api

enum class MediaType { MOVIE, TV }

data class MediaQuery(
    val tmdbId: Int,
    val type: MediaType,
    val title: String,
    val originalTitle: String? = null,
    val year: Int? = null,
    val imdbId: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
) {
    init {
        if (type == MediaType.TV) {
            require(season != null && episode != null) { "TV query requires season and episode" }
        }
    }
}

