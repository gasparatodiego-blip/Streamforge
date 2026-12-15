package com.streamforge.feature.player.navigation

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.streamforge.feature.player.PlayerRoute
import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.MediaType

object PlayerRoutes {
    const val ARG_TYPE = "type"
    const val ARG_ID = "tmdbId"
    const val ARG_TITLE = "title"
    const val ARG_ORIGINAL = "originalTitle"
    const val ARG_YEAR = "year"
    const val ARG_IMDB = "imdbId"
    const val ARG_SEASON = "season"
    const val ARG_EPISODE = "episode"

    const val ROUTE = "player/{$ARG_TYPE}/{$ARG_ID}" +
        "?$ARG_TITLE={$ARG_TITLE}&$ARG_ORIGINAL={$ARG_ORIGINAL}&$ARG_YEAR={$ARG_YEAR}" +
        "&$ARG_IMDB={$ARG_IMDB}&$ARG_SEASON={$ARG_SEASON}&$ARG_EPISODE={$ARG_EPISODE}"

    fun route(
        type: MediaType,
        tmdbId: Int,
        title: String,
        originalTitle: String? = null,
        year: Int? = null,
        imdbId: String? = null,
        season: Int? = null,
        episode: Int? = null,
    ): String {
        val typePath = if (type == MediaType.MOVIE) "movie" else "tv"
        val params = buildList {
            add("$ARG_TITLE=${Uri.encode(title)}")
            originalTitle?.let { add("$ARG_ORIGINAL=${Uri.encode(it)}") }
            year?.let { add("$ARG_YEAR=$it") }
            imdbId?.let { add("$ARG_IMDB=${Uri.encode(it)}") }
            season?.let { add("$ARG_SEASON=$it") }
            episode?.let { add("$ARG_EPISODE=$it") }
        }
        return "player/$typePath/$tmdbId?" + params.joinToString("&")
    }

    internal fun queryFrom(handle: SavedStateHandle): MediaQuery {
        val type = if (handle.get<String>(ARG_TYPE) == "tv") MediaType.TV else MediaType.MOVIE
        val season = handle.get<Int>(ARG_SEASON)?.takeIf { it >= 0 }
        val episode = handle.get<Int>(ARG_EPISODE)?.takeIf { it > 0 }
        return MediaQuery(
            tmdbId = checkNotNull(handle.get<Int>(ARG_ID)) { "tmdbId mancante" },
            type = type,
            title = handle.get<String>(ARG_TITLE).orEmpty(),
            originalTitle = handle.get<String>(ARG_ORIGINAL),
            year = handle.get<Int>(ARG_YEAR)?.takeIf { it > 0 },
            imdbId = handle.get<String>(ARG_IMDB),
            season = if (type == MediaType.TV) season ?: 1 else null,
            episode = if (type == MediaType.TV) episode ?: 1 else null,
        )
    }
}

fun NavGraphBuilder.playerGraph(onExit: () -> Unit) {
    composable(
        route = PlayerRoutes.ROUTE,
        arguments = listOf(
            navArgument(PlayerRoutes.ARG_TYPE) { type = NavType.StringType },
            navArgument(PlayerRoutes.ARG_ID) { type = NavType.IntType },
            navArgument(PlayerRoutes.ARG_TITLE) { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument(PlayerRoutes.ARG_ORIGINAL) { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument(PlayerRoutes.ARG_IMDB) { type = NavType.StringType; nullable = true; defaultValue = null },
            navArgument(PlayerRoutes.ARG_YEAR) { type = NavType.IntType; defaultValue = -1 },
            navArgument(PlayerRoutes.ARG_SEASON) { type = NavType.IntType; defaultValue = -1 },
            navArgument(PlayerRoutes.ARG_EPISODE) { type = NavType.IntType; defaultValue = -1 },
        ),
    ) {
        PlayerRoute(onExit = onExit)
    }
}
