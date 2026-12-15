package com.streamforge.feature.catalog.data

import com.streamforge.core.network.ApiConfig
import com.streamforge.core.network.tmdb.EpisodeDto
import com.streamforge.core.network.tmdb.MediaItemDto
import com.streamforge.core.network.tmdb.TmdbApi
import com.streamforge.feature.catalog.model.CatalogItem
import com.streamforge.feature.catalog.model.CatalogRow
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.Episode
import com.streamforge.feature.catalog.model.Genre
import com.streamforge.feature.catalog.model.SeasonSummary
import com.streamforge.feature.catalog.model.SortOption
import com.streamforge.feature.catalog.model.TitleDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class CatalogPage(val items: List<CatalogItem>, val page: Int, val totalPages: Int)

@Singleton
class CatalogRepository @Inject constructor(
    private val api: TmdbApi,
) {
    private val cache = TtlCache(ttlMs = 15 * 60_000L)

    /** Le righe falliscono singolarmente: una riga rotta non deve svuotare la home. */
    suspend fun homeRows(): List<CatalogRow> = coroutineScope {
        val pending = listOf(
            "Di tendenza questa settimana" to async {
                attempt { cache.get("home:trending") { api.trending("all", "week", 1).results.toItems(null) } }
            },
            "Film popolari" to async {
                attempt { cache.get("home:popular:movie") { api.popular("movie", 1).results.toItems(CatalogType.MOVIE) } }
            },
            "Serie TV popolari" to async {
                attempt { cache.get("home:popular:tv") { api.popular("tv", 1).results.toItems(CatalogType.TV) } }
            },
            "Film più votati" to async {
                attempt { cache.get("home:top:movie") { api.topRated("movie", 1).results.toItems(CatalogType.MOVIE) } }
            },
            "Serie TV più votate" to async {
                attempt { cache.get("home:top:tv") { api.topRated("tv", 1).results.toItems(CatalogType.TV) } }
            },
        )
        val results = pending.map { (title, deferred) -> title to deferred.await() }
        val rows = results.mapIndexedNotNull { index, (title, result) ->
            result.getOrNull()?.takeIf { it.isNotEmpty() }?.let { CatalogRow("row$index", title, it) }
        }
        if (rows.isEmpty()) {
            throw results.firstNotNullOfOrNull { it.second.exceptionOrNull() }
                ?: IllegalStateException("TMDB non ha restituito contenuti")
        }
        rows
    }

    suspend fun genres(type: CatalogType): List<Genre> = cache.get("genres:${type.path}") {
        api.genres(type.path).genres.map { Genre(it.id, it.name) }
    }

    suspend fun browse(type: CatalogType, sort: SortOption, genreId: Int?, page: Int): CatalogPage {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val response = api.discover(
            type = type.path,
            page = page,
            sortBy = when (sort) {
                SortOption.POPULAR -> "popularity.desc"
                SortOption.TOP_RATED -> "vote_average.desc"
                SortOption.NEWEST -> if (type == CatalogType.MOVIE) "primary_release_date.desc" else "first_air_date.desc"
            },
            withGenres = genreId?.toString(),
            minVotes = when (sort) {
                SortOption.TOP_RATED -> 300
                SortOption.NEWEST -> 10
                SortOption.POPULAR -> null
            },
            releaseDateLte = if (type == CatalogType.MOVIE) today else null,
            firstAirDateLte = if (type == CatalogType.TV) today else null,
        )
        // TMDB non serve oltre la pagina 500.
        return CatalogPage(response.results.toItems(type), response.page, response.totalPages.coerceAtMost(500))
    }

    suspend fun search(query: String): List<CatalogItem> =
        api.searchMulti(query, 1, false).results
            .toItems(null)
            .distinctBy { it.type to it.id }

    suspend fun detail(type: CatalogType, id: Int): TitleDetail = cache.get("detail:${type.path}:$id") {
        when (type) {
            CatalogType.MOVIE -> {
                val d = api.movieDetail(id, "external_ids")
                TitleDetail(
                    id = d.id,
                    type = type,
                    title = d.title,
                    originalTitle = d.originalTitle,
                    overview = d.overview.orEmpty(),
                    posterUrl = image(d.posterPath, "w500"),
                    backdropUrl = image(d.backdropPath, "w1280"),
                    year = d.releaseDate.year(),
                    rating = d.voteAverage,
                    runtimeMinutes = d.runtime,
                    genres = d.genres.map { it.name },
                    imdbId = d.imdbId,
                    seasons = emptyList(),
                )
            }
            CatalogType.TV -> {
                val d = api.tvDetail(id, "external_ids")
                TitleDetail(
                    id = d.id,
                    type = type,
                    title = d.name,
                    originalTitle = d.originalName,
                    overview = d.overview.orEmpty(),
                    posterUrl = image(d.posterPath, "w500"),
                    backdropUrl = image(d.backdropPath, "w1280"),
                    year = d.firstAirDate.year(),
                    rating = d.voteAverage,
                    runtimeMinutes = d.episodeRunTime.firstOrNull(),
                    genres = d.genres.map { it.name },
                    imdbId = d.externalIds?.imdbId,
                    // Stagioni regolari prima, "Speciali" (stagione 0) in fondo.
                    seasons = d.seasons
                        .filter { it.episodeCount > 0 }
                        .sortedWith(compareBy({ it.seasonNumber == 0 }, { it.seasonNumber }))
                        .map { SeasonSummary(it.seasonNumber, it.name.ifBlank { "Stagione ${it.seasonNumber}" }, it.episodeCount) },
                )
            }
        }
    }

    suspend fun season(tvId: Int, season: Int): List<Episode> = cache.get("season:$tvId:$season") {
        api.season(tvId, season).episodes.map { it.toEpisode() }
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun List<MediaItemDto>.toItems(forced: CatalogType?): List<CatalogItem> = mapNotNull { it.toItem(forced) }

private fun MediaItemDto.toItem(forced: CatalogType?): CatalogItem? {
    val type = forced ?: when (mediaType) {
        "movie" -> CatalogType.MOVIE
        "tv" -> CatalogType.TV
        else -> return null // persone e altri risultati di search/multi
    }
    val label = (title ?: name)?.takeIf { it.isNotBlank() } ?: return null
    return CatalogItem(
        id = id,
        type = type,
        title = label,
        overview = overview.orEmpty(),
        posterUrl = image(posterPath, "w342"),
        backdropUrl = image(backdropPath, "w1280"),
        year = (releaseDate ?: firstAirDate).year(),
        rating = voteAverage,
    )
}

private fun EpisodeDto.toEpisode() = Episode(
    seasonNumber = seasonNumber,
    number = episodeNumber,
    title = name.ifBlank { "Episodio $episodeNumber" },
    overview = overview.orEmpty(),
    stillUrl = image(stillPath, "w300"),
    runtimeMinutes = runtime,
    airDate = airDate,
)

private fun String?.year(): Int? = this?.take(4)?.toIntOrNull()

private fun image(path: String?, size: String): String? =
    path?.takeIf { it.isNotBlank() }?.let { "${ApiConfig.TMDB_IMAGE_BASE_URL}$size$it" }

private class TtlCache(private val ttlMs: Long) {
    private val mutex = Mutex()
    private val entries = HashMap<String, Pair<Long, Any>>()

    @Suppress("UNCHECKED_CAST")
    suspend fun <T : Any> get(key: String, load: suspend () -> T): T {
        val now = System.currentTimeMillis()
        mutex.withLock {
            entries[key]?.let { (storedAt, value) -> if (now - storedAt < ttlMs) return value as T }
        }
        val value = load()
        mutex.withLock { entries[key] = now to value }
        return value
    }
}