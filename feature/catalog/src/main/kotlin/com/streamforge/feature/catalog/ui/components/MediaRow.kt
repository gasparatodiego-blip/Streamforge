package com.streamforge.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.streamforge.core.designsystem.theme.LocalSpacing
import com.streamforge.feature.catalog.model.CatalogItem
import com.streamforge.feature.catalog.model.CatalogRow

@Composable
fun MediaRow(
    row: CatalogRow,
    onItemClick: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    Column(modifier) {
        Text(
            text = row.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = spacing.overscanHorizontal, bottom = spacing.xs),
        )
        LazyRow(
            // Padding verticale: lascia spazio alla card ingrandita quando ha il focus.
            contentPadding = PaddingValues(horizontal = spacing.overscanHorizontal, vertical = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            items(row.items, key = { "${it.type}-${it.id}" }) { item ->
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.width(140.dp),
                )
            }
        }
    }
}