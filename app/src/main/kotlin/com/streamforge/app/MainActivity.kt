package com.streamforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.core.designsystem.theme.StreamForgeTheme
import com.streamforge.core.network.ApiConfig
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.PlayRequest
import com.streamforge.feature.catalog.navigation.CatalogRoutes
import com.streamforge.feature.catalog.navigation.catalogGraph
import com.streamforge.feature.player.navigation.PlayerRoutes
import com.streamforge.feature.player.navigation.playerGraph
import com.streamforge.provider.api.MediaType
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var apiConfig: ApiConfig

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StreamForgeTheme {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        if (apiConfig.hasTmdbCredentials) AppNavHost() else MissingKeyScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = CatalogRoutes.HOME) {
        catalogGraph(
            navController = navController,
            onPlay = { request -> navController.navigate(request.toPlayerRoute()) },
        )
        playerGraph(onExit = { navController.popBackStack() })
    }
}

private fun PlayRequest.toPlayerRoute(): String = PlayerRoutes.route(
    type = if (type == CatalogType.MOVIE) MediaType.MOVIE else MediaType.TV,
    tmdbId = tmdbId,
    title = title,
    originalTitle = originalTitle,
    year = year,
    imdbId = imdbId,
    season = season,
    episode = episode,
)

@Composable
private fun MissingKeyScreen() {
    val spacing = LocalSpacing.current
    Box(Modifier.fillMaxSize().padding(spacing.overscanHorizontal), contentAlignment = Alignment.Center) {
        Text(
            text = "Chiave TMDB mancante.\nAggiungi TMDB_READ_TOKEN (o TMDB_API_KEY) in local.properties e ricompila.",
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
