package com.streamforge.feature.catalog.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.streamforge.core.designsystem.component.touchClickable
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.feature.catalog.model.CatalogItem
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.ui.components.ErrorState
import com.streamforge.feature.catalog.ui.components.LoadingState
import com.streamforge.feature.catalog.ui.components.MediaRow
import com.streamforge.feature.catalog.ui.components.metaLine

@Composable
fun HomeRoute(
    onOpenDetail: (CatalogType, Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBrowse: (CatalogType) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        HomeUiState.Loading -> LoadingState()
        is HomeUiState.Error -> ErrorState(message = s.message, onRetry = viewModel::load)
        is HomeUiState.Ready -> HomeContent(s, onOpenDetail, onOpenSearch, onOpenBrowse)
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Ready,
    onOpenDetail: (CatalogType, Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBrowse: (CatalogType) -> Unit,
) {
    val spacing = LocalSpacing.current
    val heroFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { heroFocus.requestFocus() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = spacing.overscanVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        item(key = "nav") { TopNav(onOpenSearch, onOpenBrowse) }
        state.hero?.let { hero ->
            item(key = "hero") {
                Hero(item = hero, focusRequester = heroFocus, onOpen = { onOpenDetail(hero.type, hero.id) })
            }
        }
        items(state.rows, key = { it.key }) { row ->
            MediaRow(row = row, onItemClick = { onOpenDetail(it.type, it.id) })
        }
    }
}

@Composable
private fun TopNav(onOpenSearch: () -> Unit, onOpenBrowse: (CatalogType) -> Unit) {
    val spacing = LocalSpacing.current
    val narrow = LocalConfiguration.current.screenWidthDp < 600
    val openMovies = { onOpenBrowse(CatalogType.MOVIE) }
    val openTv = { onOpenBrowse(CatalogType.TV) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.overscanHorizontal, end = spacing.overscanHorizontal, top = spacing.overscanVertical),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (narrow) {
            Spacer(Modifier.weight(1f))
        } else {
            Text(
                text = "StreamForge",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(onClick = onOpenSearch, modifier = Modifier.touchClickable(onOpenSearch)) { Text("Cerca") }
        OutlinedButton(onClick = openMovies, modifier = Modifier.touchClickable(openMovies)) { Text("Film") }
        OutlinedButton(onClick = openTv, modifier = Modifier.touchClickable(openTv)) { Text("Serie TV") }
    }
}

@Composable
private fun Hero(item: CatalogItem, focusRequester: FocusRequester, onOpen: () -> Unit) {
    val spacing = LocalSpacing.current
    val bg = MaterialTheme.colorScheme.background
    val narrow = LocalConfiguration.current.screenWidthDp < 600
    Box(
        Modifier
            .fillMaxWidth()
            .height(if (narrow) 460.dp else 400.dp),
    ) {
        AsyncImage(
            model = item.backdropUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to bg, 0.5f to bg.copy(alpha = 0.7f), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to bg)))
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = spacing.overscanHorizontal, vertical = spacing.lg)
                .fillMaxWidth(if (narrow) 1f else 0.5f),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Text(
                text = item.title,
                style = if (narrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metaLine(item.year, null, item.rating, if (item.type == CatalogType.TV) "Serie TV" else "Film"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = item.overview,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Button(
                onClick = onOpen,
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .touchClickable(onOpen),
            ) { Text("Guarda ora") }
        }
    }
}