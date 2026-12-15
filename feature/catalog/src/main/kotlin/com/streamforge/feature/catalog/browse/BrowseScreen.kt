@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.streamforge.feature.catalog.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.streamforge.core.designsystem.component.touchClickable
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.SortOption
import com.streamforge.feature.catalog.ui.components.ErrorState
import com.streamforge.feature.catalog.ui.components.LoadingState
import com.streamforge.feature.catalog.ui.components.PosterCard

@Composable
fun BrowseRoute(
    onOpenDetail: (CatalogType, Int) -> Unit,
    viewModel: BrowseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BrowseScreen(
        state = state,
        onOpenDetail = onOpenDetail,
        onSort = viewModel::selectSort,
        onGenre = viewModel::selectGenre,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::reload,
    )
}

@Composable
private fun BrowseScreen(
    state: BrowseUiState,
    onOpenDetail: (CatalogType, Int) -> Unit,
    onSort: (SortOption) -> Unit,
    onGenre: (Int?) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(top = spacing.overscanVertical)) {
        Text(
            text = if (state.type == CatalogType.MOVIE) "Film" else "Serie TV",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = spacing.overscanHorizontal),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.overscanHorizontal, vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            items(SortOption.entries, key = { "sort-${it.name}" }) { option ->
                val select = { onSort(option) }
                val base = if (option == SortOption.POPULAR) Modifier.focusRequester(firstFocus) else Modifier
                FilterChip(
                    selected = option == state.sort,
                    onClick = select,
                    modifier = base.touchClickable(select),
                ) { Text(option.label) }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = spacing.overscanHorizontal, vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            item(key = "genre-all") {
                val selectAll = { onGenre(null) }
                FilterChip(
                    selected = state.selectedGenreId == null,
                    onClick = selectAll,
                    modifier = Modifier.touchClickable(selectAll),
                ) { Text("Tutti") }
            }
            items(state.genres, key = { "genre-${it.id}" }) { genre ->
                val select = { onGenre(genre.id) }
                FilterChip(
                    selected = genre.id == state.selectedGenreId,
                    onClick = select,
                    modifier = Modifier.touchClickable(select),
                ) { Text(genre.name) }
            }
        }

        when {
            state.items.isEmpty() && state.loading -> LoadingState()
            state.items.isEmpty() && state.error != null -> ErrorState(message = state.error, onRetry = onRetry)
            state.items.isEmpty() -> LoadingState(label = "Nessun titolo con questi filtri")
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                contentPadding = PaddingValues(horizontal = spacing.overscanHorizontal, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(state.items, key = { _, item -> "${item.type}-${item.id}" }) { index, item ->
                    // Paginazione: quando focus o scroll si avvicinano al fondo, carica la pagina successiva.
                    if (index >= state.items.size - 10) {
                        LaunchedEffect(state.items.size) { onLoadMore() }
                    }
                    PosterCard(
                        item = item,
                        onClick = { onOpenDetail(item.type, item.id) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state.error != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Button(onClick = onLoadMore, modifier = Modifier.touchClickable(onLoadMore)) {
                            Text("Caricamento fallito, riprova")
                        }
                    }
                }
            }
        }
    }
}