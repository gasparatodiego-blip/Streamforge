package com.streamforge.feature.catalog.navigation

import android.net.Uri
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.streamforge.feature.catalog.browse.BrowseRoute
import com.streamforge.feature.catalog.detail.DetailRoute
import com.streamforge.feature.catalog.home.HomeRoute
import com.streamforge.feature.catalog.link.LinkEditorRoute
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.LinkTarget
import com.streamforge.feature.catalog.model.PlayRequest
import com.streamforge.feature.catalog.search.SearchRoute

object CatalogRoutes {
    const val ARG_TYPE = "type"
    const val ARG_ID = "id"
    const val ARG_SEASON = "season"
    const val ARG_EPISODE = "episode"
    const val ARG_TITLE = "title"

    const val HOME = "home"
    const val SEARCH = "search"
    const val BROWSE = "browse/{$ARG_TYPE}"
    const val DETAIL = "detail/{$ARG_TYPE}/{$ARG_ID}"
    const val LINK = "link/{$ARG_TYPE}/{$ARG_ID}" +
        "?$ARG_SEASON={$ARG_SEASON}&$ARG_EPISODE={$ARG_EPISODE}&$ARG_TITLE={$ARG_TITLE}"

    fun browse(type: CatalogType) = "browse/${type.path}"
    fun detail(type: CatalogType, id: Int) = "detail/${type.path}/$id"
    fun link(target: LinkTarget) =
        "link/${target.type.path}/${target.tmdbId}" +
            "?$ARG_SEASON=${target.season ?: 0}&$ARG_EPISODE=${target.episode ?: 0}" +
            "&$ARG_TITLE=${Uri.encode(target.title)}"
}

fun NavGraphBuilder.catalogGraph(
    navController: NavController,
    onPlay: (PlayRequest) -> Unit,
) {
    val openDetail: (CatalogType, Int) -> Unit = { type, id ->
        navController.navigate(CatalogRoutes.detail(type, id))
    }

    composable(CatalogRoutes.HOME) {
        HomeRoute(
            onOpenDetail = openDetail,
            onOpenSearch = { navController.navigate(CatalogRoutes.SEARCH) },
            onOpenBrowse = { navController.navigate(CatalogRoutes.browse(it)) },
        )
    }
    composable(
        route = CatalogRoutes.BROWSE,
        arguments = listOf(navArgument(CatalogRoutes.ARG_TYPE) { type = NavType.StringType }),
    ) {
        BrowseRoute(onOpenDetail = openDetail)
    }
    composable(CatalogRoutes.SEARCH) {
        SearchRoute(onOpenDetail = openDetail)
    }
    composable(
        route = CatalogRoutes.DETAIL,
        arguments = listOf(
            navArgument(CatalogRoutes.ARG_TYPE) { type = NavType.StringType },
            navArgument(CatalogRoutes.ARG_ID) { type = NavType.IntType },
        ),
    ) {
        DetailRoute(
            onPlay = onPlay,
            onEditLink = { target -> navController.navigate(CatalogRoutes.link(target)) },
        )
    }
    composable(
        route = CatalogRoutes.LINK,
        arguments = listOf(
            navArgument(CatalogRoutes.ARG_TYPE) { type = NavType.StringType },
            navArgument(CatalogRoutes.ARG_ID) { type = NavType.IntType },
            navArgument(CatalogRoutes.ARG_SEASON) { type = NavType.IntType; defaultValue = 0 },
            navArgument(CatalogRoutes.ARG_EPISODE) { type = NavType.IntType; defaultValue = 0 },
            navArgument(CatalogRoutes.ARG_TITLE) { type = NavType.StringType; nullable = true; defaultValue = null },
        ),
    ) {
        LinkEditorRoute(onDone = { navController.popBackStack() })
    }
}