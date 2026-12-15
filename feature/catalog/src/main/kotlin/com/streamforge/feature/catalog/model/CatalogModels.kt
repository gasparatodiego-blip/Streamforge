package com.streamforge.feature.catalog.model

enum class CatalogType(val path: String) {
    MOVIE("movie"), TV("tv");

    companion object {
        fun fromPath(path: String?): CatalogType = entries.firstOrNull { it.path == path } ?: MOVIE
    }
}

data class CatalogItem(
    val id: Int,
    val type: CatalogType,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val year: Int?,
    val rating: Double,
)

data class CatalogRow(val key: String, val title: String, val items: List<CatalogItem>)

data class Genre(val id: Int, val name: String)

enum class SortOption(val label: String) {
    POPULAR("Popolari"),
    TOP_RATED("Più votati"),
    NEWEST("Più recenti"),
}

data class SeasonSummary(val number: Int, val name: String, val episodeCount: Int)

data class Episode(
    val seasonNumber: Int,
    val number: Int,
    val title: String,
    val overview: String,
    val stillUrl: String?,
    val runtimeMinutes: Int?,
    val airDate: String?,
)

data class TitleDetail(
    val id: Int,
    val type: CatalogType,
    val title: String,
    val originalTitle: String?,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val year: Int?,
    val rating: Double,
    val runtimeMinutes: Int?,
    val genres: List<String>,
    val imdbId: String?,
    val seasons: List<SeasonSummary>,
)

/** Cosa il catalogo chiede al player. Nella fase 4 diventa un MediaQuery del contratto provider. */
data class PlayRequest(
    val tmdbId: Int,
    val type: CatalogType,
    val title: String,
    val originalTitle: String?,
    val year: Int?,
    val imdbId: String?,
    val season: Int? = null,
    val episode: Int? = null,
) {
    fun describe(): String =
        if (season != null && episode != null) "$title S${season}E$episode" else title
}