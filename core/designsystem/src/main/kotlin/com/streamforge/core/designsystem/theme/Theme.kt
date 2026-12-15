package com.streamforge.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.darkColorScheme

private val SfColorScheme = darkColorScheme(
    primary = SfPalette.Amber,
    onPrimary = SfPalette.OnAmber,
    primaryContainer = SfPalette.AmberContainer,
    onPrimaryContainer = SfPalette.OnAmberContainer,
    secondary = SfPalette.OnSurfaceVariant,
    onSecondary = SfPalette.Background,
    tertiary = SfPalette.Amber,
    background = SfPalette.Background,
    onBackground = SfPalette.OnSurface,
    surface = SfPalette.Surface,
    onSurface = SfPalette.OnSurface,
    surfaceVariant = SfPalette.SurfaceVariant,
    onSurfaceVariant = SfPalette.OnSurfaceVariant,
    inverseSurface = SfPalette.OnSurface,
    inverseOnSurface = SfPalette.Background,
    error = SfPalette.Error,
    onError = SfPalette.OnError,
    border = SfPalette.Amber,
    borderVariant = SfPalette.BorderMuted,
    scrim = SfPalette.Scrim,
)

private val SfShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class Spacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val overscanHorizontal: Dp = 48.dp,
    val overscanVertical: Dp = 27.dp,
    val focusRing: Dp = 3.dp,
)

val LocalSpacing = staticCompositionLocalOf { Spacing() }

@Composable
fun StreamForgeTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSpacing provides Spacing()) {
        MaterialTheme(
            colorScheme = SfColorScheme,
            shapes = SfShapes,
            content = content,
        )
    }
}

