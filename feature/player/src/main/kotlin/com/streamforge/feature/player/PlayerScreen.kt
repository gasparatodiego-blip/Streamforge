package com.streamforge.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import com.streamforge.core.designsystem.component.touchClickable
import com.streamforge.core.designsystem.theme.LocalSpacing
import kotlinx.coroutines.delay

private const val OVERLAY_TIMEOUT_MS = 5_000L

private enum class OverlayFocus { PLAY, SEEK }

@Composable
fun PlayerRoute(
    onExit: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStop() }
    ImmersiveMode()
    PlayerScreen(
        player = viewModel.player,
        state = state,
        onTogglePlay = viewModel::togglePlay,
        onSeekBy = viewModel::seekBy,
        onSeekToFraction = viewModel::seekToFraction,
        onNextSource = viewModel::nextSource,
        onToggleSubtitles = viewModel::toggleSubtitles,
        onRetry = viewModel::retry,
        onExit = onExit,
    )
}

@Composable
private fun PlayerScreen(
    player: Player,
    state: PlayerUiState,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onNextSource: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    var overlayVisible by remember { mutableStateOf(true) }
    var focusTarget by remember { mutableStateOf(OverlayFocus.PLAY) }
    var interaction by remember { mutableIntStateOf(0) }
    val rootFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val seekFocus = remember { FocusRequester() }
    val playing = state.phase == PlayerPhase.PLAYING

    fun show(target: OverlayFocus) {
        focusTarget = target
        overlayVisible = true
        interaction++
    }

    // Auto-hide: 5 s senza input mentre il video scorre.
    LaunchedEffect(overlayVisible, interaction, state.isPlaying) {
        if (overlayVisible && state.isPlaying) {
            delay(OVERLAY_TIMEOUT_MS)
            overlayVisible = false
        }
    }
    LaunchedEffect(state.ended) { if (state.ended) show(OverlayFocus.PLAY) }

    // Il focus segue l'overlay: nascosto -> radice (intercetta i tasti), visibile -> play o barra.
    LaunchedEffect(overlayVisible, focusTarget, state.phase) {
        if (state.phase == PlayerPhase.FAILED) return@LaunchedEffect
        withFrameNanos { }
        runCatching {
            when {
                !playing || !overlayVisible -> rootFocus.requestFocus()
                focusTarget == OverlayFocus.SEEK -> seekFocus.requestFocus()
                else -> playFocus.requestFocus()
            }
        }
    }

    // INDIETRO con overlay visibile lo chiude; con overlay nascosto esce dal player.
    BackHandler(enabled = playing && overlayVisible) { overlayVisible = false }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || !playing) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.MediaPlayPause -> { onTogglePlay(); show(OverlayFocus.PLAY); true }
                    Key.MediaPlay -> { if (!state.isPlaying) onTogglePlay(); show(OverlayFocus.PLAY); true }
                    Key.MediaPause -> { if (state.isPlaying) onTogglePlay(); show(OverlayFocus.PLAY); true }
                    Key.MediaFastForward -> { onSeekBy(30_000); show(OverlayFocus.SEEK); true }
                    Key.MediaRewind -> { onSeekBy(-30_000); show(OverlayFocus.SEEK); true }
                    else -> if (!overlayVisible) {
                        when (event.key) {
                            Key.DirectionLeft -> { onSeekBy(-10_000); show(OverlayFocus.SEEK); true }
                            Key.DirectionRight -> { onSeekBy(10_000); show(OverlayFocus.SEEK); true }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter,
                            Key.DirectionUp, Key.DirectionDown -> { show(OverlayFocus.PLAY); true }
                            else -> false
                        }
                    } else {
                        interaction++ // qualsiasi tasto con overlay visibile riavvia il timer
                        false
                    }
                }
            }
            .focusRequester(rootFocus)
            .focusable()
            .pointerInput(playing) {
                detectTapGestures {
                    if (playing) {
                        if (overlayVisible) overlayVisible = false else show(OverlayFocus.PLAY)
                    }
                }
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setKeepContentOnPlayerReset(true)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    this.player = player
                }
            },
            update = { it.player = player },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        when (state.phase) {
            PlayerPhase.RESOLVING -> CenterMessage("Cerco le sorgenti per ${state.title}…")
            PlayerPhase.FAILED -> FailureView(
                message = state.error ?: "Riproduzione non riuscita",
                onRetry = onRetry,
                onExit = onExit,
            )
            PlayerPhase.PLAYING -> AnimatedVisibility(
                visible = overlayVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                PlayerOverlay(
                    player = player,
                    state = state,
                    playFocus = playFocus,
                    seekFocus = seekFocus,
                    onTogglePlay = onTogglePlay,
                    onSeekBy = onSeekBy,
                    onSeekToFraction = onSeekToFraction,
                    onNextSource = onNextSource,
                    onToggleSubtitles = onToggleSubtitles,
                )
            }
        }
    }
}

@Composable
private fun PlayerOverlay(
    player: Player,
    state: PlayerUiState,
    playFocus: FocusRequester,
    seekFocus: FocusRequester,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onNextSource: () -> Unit,
    onToggleSubtitles: () -> Unit,
) {
    val spacing = LocalSpacing.current
    var positionMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    // Polling solo mentre l'overlay è visibile: a overlay nascosto non costa nulla.
    LaunchedEffect(player) {
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0)
            bufferedMs = player.bufferedPosition.coerceAtLeast(0)
            durationMs = player.duration.takeIf { it > 0 } ?: 0L
            delay(500)
        }
    }

    val rewind = { onSeekBy(-10_000) }
    val forward = { onSeekBy(10_000) }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.7f),
                        0.25f to Color.Transparent,
                        0.6f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.85f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = spacing.overscanHorizontal, vertical = spacing.overscanVertical),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            state.sourceLabel?.let {
                Text(text = it, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = spacing.overscanHorizontal, vertical = spacing.overscanVertical),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text(formatTime(positionMs), style = MaterialTheme.typography.labelLarge, color = Color.White)
                Spacer(Modifier.weight(1f))
                Text(formatTime(durationMs), style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.7f))
            }
            SeekBar(
                positionMs = positionMs,
                bufferedMs = bufferedMs,
                durationMs = durationMs,
                focusRequester = seekFocus,
                onSeekBy = onSeekBy,
                onSeekToFraction = onSeekToFraction,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = rewind, modifier = Modifier.touchClickable(rewind)) { GlyphIcon(Glyph.REWIND) }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .focusRequester(playFocus)
                        .touchClickable(onTogglePlay),
                ) { GlyphIcon(if (state.isPlaying) Glyph.PAUSE else Glyph.PLAY) }
                IconButton(onClick = forward, modifier = Modifier.touchClickable(forward)) { GlyphIcon(Glyph.FORWARD) }
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = onToggleSubtitles, modifier = Modifier.touchClickable(onToggleSubtitles)) {
                    Text(if (state.subtitlesEnabled) "Sottotitoli: sì" else "Sottotitoli: no")
                }
                if (state.sourceCount > 1) {
                    OutlinedButton(onClick = onNextSource, modifier = Modifier.touchClickable(onNextSource)) {
                        Text("Cambia sorgente")
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterMessage(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FailureView(message: String, onRetry: () -> Unit, onExit: () -> Unit) {
    val spacing = LocalSpacing.current
    val retryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { retryFocus.requestFocus() } }
    Column(
        modifier = Modifier.fillMaxSize().padding(spacing.overscanHorizontal),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .focusRequester(retryFocus)
                    .touchClickable(onRetry),
            ) { Text("Riprova") }
            OutlinedButton(onClick = onExit, modifier = Modifier.touchClickable(onExit)) { Text("Indietro") }
        }
    }
}

/** Schermo intero su telefono e schermo sempre acceso durante il playback. Su TV non cambia nulla. */
@Composable
private fun ImmersiveMode() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = false
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
