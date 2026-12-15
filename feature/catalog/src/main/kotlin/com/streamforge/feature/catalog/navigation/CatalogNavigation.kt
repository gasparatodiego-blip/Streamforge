package com.streamforge.feature.catalog.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.streamforge.feature.catalog.browse.BrowseRoute
import com.streamforge.feature.catalog.detail.DetailRoute
import com.streamforge.feature.catalog.home.HomeRoute
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.PlayRequest
import com.streamforge.feature.catalog.search.SearchRoute

object CatalogRoutes {
    const val ARG_TYPE = "type"
    const val ARG_ID = "id"

    const val HOME = "home"
    const val SEARCH = "search"
    const val BROWSE = "browse/{$ARG_TYPE}"
    const val DETAIL = "detail/{$ARG_TYPE}/{$ARG_ID}"

    fun browse(type: CatalogType) = "browse/${type.path}"
    fun detail(type: CatalogType, id: Int) = "detail/${type.path}/$id"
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
        DetailRoute(onPlay = onPlay)
    }
}