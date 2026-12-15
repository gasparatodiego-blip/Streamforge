@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.streamforge.feature.catalog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardBorder
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.streamforge.core.designsystem.component.touchClickable
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.feature.catalog.model.CatalogItem
import java.util.Locale

/** Anello di focus ambra, l'unico accento dell'interfaccia. */
@Composable
internal fun sfFocusBorder(): CardBorder = CardDefaults.border(
    focusedBorder = Border(
        border = BorderStroke(LocalSpacing.current.focusRing, MaterialTheme.colorScheme.border),
        shape = MaterialTheme.shapes.medium,
    ),
)

@Composable
fun PosterCard(
    item: CatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .aspectRatio(2f / 3f)
            .touchClickable(onClick),
        shape = CardDefaults.shape(shape = MaterialTheme.shapes.medium),
        colors = CardDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        scale = CardDefaults.scale(focusedScale = 1.06f),
        border = sfFocusBorder(),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (item.posterUrl != null) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center).padding(8.dp),
                )
            }
        }
    }
}

fun metaLine(year: Int?, runtimeMinutes: Int?, rating: Double, extra: String? = null): String =
    listOfNotNull(
        extra,
        year?.toString(),
        runtimeMinutes?.takeIf { it > 0 }?.let { "$it min" },
        rating.takeIf { it > 0 }?.let { String.format(Locale.ITALY, "★ %.1f", it) },
    ).joinToString("  ·  ")