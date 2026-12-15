package com.streamforge.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import java.util.Locale

internal enum class Glyph { PLAY, PAUSE, REWIND, FORWARD }

/** Icone disegnate a mano: evitano la dipendenza da material-icons-extended (diversi MB). */
@Composable
internal fun GlyphIcon(glyph: Glyph, modifier: Modifier = Modifier.size(22.dp)) {
    val color = LocalContentColor.current
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (glyph) {
            Glyph.PLAY -> drawPath(triangle(w * 0.22f, w * 0.88f, h, pointRight = true), color)
            Glyph.PAUSE -> {
                drawRect(color, topLeft = Offset(w * 0.2f, h * 0.15f), size = Size(w * 0.22f, h * 0.7f))
                drawRect(color, topLeft = Offset(w * 0.58f, h * 0.15f), size = Size(w * 0.22f, h * 0.7f))
            }
            Glyph.REWIND -> {
                drawPath(triangle(w * 0.02f, w * 0.5f, h, pointRight = false), color)
                drawPath(triangle(w * 0.5f, w * 0.98f, h, pointRight = false), color)
            }
            Glyph.FORWARD -> {
                drawPath(triangle(w * 0.02f, w * 0.5f, h, pointRight = true), color)
                drawPath(triangle(w * 0.5f, w * 0.98f, h, pointRight = true), color)
            }
        }
    }
}

private fun triangle(left: Float, right: Float, h: Float, pointRight: Boolean): Path = Path().apply {
    if (pointRight) {
        moveTo(left, h * 0.15f); lineTo(right, h * 0.5f); lineTo(left, h * 0.85f)
    } else {
        moveTo(right, h * 0.15f); lineTo(left, h * 0.5f); lineTo(right, h * 0.85f)
    }
    close()
}

/**
 * Barra di avanzamento: con il focus, SINISTRA/DESTRA spostano di 10 s (tenendo premuto si ripete).
 * Al tocco salta al punto toccato.
 */
@Composable
internal fun SeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    focusRequester: FocusRequester,
    onSeekBy: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> { onSeekBy(-10_000); true }
                    Key.DirectionRight -> { onSeekBy(10_000); true }
                    else -> false
                }
            }
            .focusable()
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    if (durationMs > 0) onSeekToFraction((offset.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val played = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        val buffered = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        val stroke = (if (focused) 6.dp else 4.dp).toPx()
        val y = size.height / 2
        drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width * buffered, y), stroke, StrokeCap.Round)
        drawLine(accent, Offset(0f, y), Offset(size.width * played, y), stroke, StrokeCap.Round)
        drawCircle(
            color = if (focused) accent else Color.White,
            radius = (if (focused) 10.dp else 6.dp).toPx(),
            center = Offset(size.width * played, y),
        )
    }
}

internal fun formatTime(ms: Long): String {
    if (ms <= 0) return "--:--"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.ROOT, "%02d:%02d", m, s)
}
