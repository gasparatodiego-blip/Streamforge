@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.streamforge.feature.catalog.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.streamforge.core.designsystem.component.touchClickable
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.Episode
import com.streamforge.feature.catalog.model.PlayRequest
import com.streamforge.feature.catalog.model.TitleDetail
import com.streamforge.feature.catalog.ui.components.ErrorState
import com.streamforge.feature.catalog.ui.components.LoadingState
import com.streamforge.feature.catalog.ui.components.metaLine
import com.streamforge.feature.catalog.ui.components.sfFocusBorder

@Composable
fun DetailRoute(
    onPlay: (PlayRequest) -> Unit,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val detail = state.detail
    val error = state.error
    when {
        detail == null && error != null -> ErrorState(message = error, onRetry = viewModel::load)
        detail == null -> LoadingState()
        else -> DetailContent(
            state = state,
            detail = detail,
            onSelectSeason = viewModel::selectSeason,
            onPlay = { season, episode -> viewModel.playRequest(season, episode)?.let(onPlay) },
        )
    }
}

@Composable
private fun DetailContent(
    state: DetailUiState,
    detail: TitleDetail,
    onSelectSeason: (Int) -> Unit,
    onPlay: (season: Int?, episode: Int?) -> Unit,
) {
    val spacing = LocalSpacing.current
    val playFocus = remember { FocusRequester() }
    LaunchedEffect(detail.id) { runCatching { playFocus.requestFocus() } }

    val isTv = detail.type == CatalogType.TV
    val playSeason = state.selectedSeason ?: detail.seasons.firstOrNull()?.number
    val playEpisode = state.episodes.firstOrNull()?.number ?: 1

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = spacing.overscanVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item(key = "header") {
            DetailHeader(
                detail = detail,
                playLabel = if (isTv && playSeason != null) "Riproduci S$playSeason E$playEpisode" else "Riproduci",
                playFocus = playFocus,
                onPlay = { if (isTv) onPlay(playSeason, playEpisode) else onPlay(null, null) },
            )
        }

        if (isTv && detail.seasons.isNotEmpty()) {
            item(key = "seasons") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.overscanHorizontal, vertical = spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    items(detail.seasons, key = { "season-${it.number}" }) { season ->
                        val select = { onSelectSeason(season.number) }
                        FilterChip(
                            selected = season.number == state.selectedSeason,
                            onClick = select,
                            modifier = Modifier.touchClickable(select),
                        ) { Text(season.name) }
                    }
                }
            }
            when {
                state.episodesLoading -> item(key = "ep-loading") {
                    Text(
                        text = "Caricamento episodi…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.overscanHorizontal),
                    )
                }
                state.episodesError != null -> item(key = "ep-error") {
                    val retry = { state.selectedSeason?.let(onSelectSeason); Unit }
                    Button(
                        onClick = retry,
                        modifier = Modifier
                            .padding(horizontal = spacing.overscanHorizontal)
                            .touchClickable(retry),
                    ) { Text("Episodi non caricati, riprova") }
                }
                else -> items(state.episodes, key = { "ep-${it.seasonNumber}-${it.number}" }) { episode ->
                    EpisodeCard(episode = episode, onClick = { onPlay(episode.seasonNumber, episode.number) })
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(
    detail: TitleDetail,
    playLabel: String,
    playFocus: FocusRequester,
    onPlay: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val bg = MaterialTheme.colorScheme.background
    val narrow = LocalConfiguration.current.screenWidthDp < 600
    Box(
        Modifier
            .fillMaxWidth()
            .height(if (narrow) 520.dp else 440.dp),
    ) {
        AsyncImage(
            model = detail.backdropUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to bg, 0.55f to bg.copy(alpha = 0.75f), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to bg)))
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = spacing.overscanHorizontal, vertical = spacing.lg)
                .fillMaxWidth(if (narrow) 1f else 0.55f),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Text(
                text = detail.title,
                style = if (narrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metaLine(detail.year, detail.runtimeMinutes, detail.rating),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (detail.genres.isNotEmpty()) {
                Text(
                    text = detail.genres.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = detail.overview.ifBlank { "Trama non disponibile in italiano." },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .focusRequester(playFocus)
                        .touchClickable(onPlay),
                ) { Text(playLabel) }
            }
        }
    }
}

@Composable
private fun EpisodeCard(episode: Episode, onClick: () -> Unit) {
    val spacing = LocalSpacing.current
    Card(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = spacing.overscanHorizontal)
            .fillMaxWidth()
            .height(112.dp)
            .touchClickable(onClick),
        shape = CardDefaults.shape(shape = MaterialTheme.shapes.medium),
        colors = CardDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        scale = CardDefaults.scale(focusedScale = 1.02f),
        border = sfFocusBorder(),
    ) {
        Row(Modifier.fillMaxSize()) {
            AsyncImage(
                model = episode.stillUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Column(
                modifier = Modifier.weight(1f).padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = "${episode.number}. ${episode.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(episode.airDate, episode.runtimeMinutes?.let { "$it min" }).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}