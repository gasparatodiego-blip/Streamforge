package com.streamforge.feature.catalog.model

/** Il titolo o l'episodio a cui associare un link. Per i film season ed episode sono null. */
data class LinkTarget(
    val type: CatalogType,
    val tmdbId: Int,
    val title: String,
    val season: Int? = null,
    val episode: Int? = null,
)
