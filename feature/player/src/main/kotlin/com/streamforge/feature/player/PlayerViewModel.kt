package com.streamforge.feature.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.streamforge.core.db.settings.SettingsRepository
import com.streamforge.core.player.PlaybackPreferences
import com.streamforge.core.player.PlayerFactory
import com.streamforge.core.player.pipeline.PlaybackPipeline
import com.streamforge.core.player.pipeline.SourceSelector
import com.streamforge.feature.player.navigation.PlayerRoutes
import com.streamforge.provider.api.MediaQuery
import com.streamforge.provider.api.MediaType
import com.streamforge.provider.api.Quality
import com.streamforge.provider.api.StreamCandidate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PlayerPhase { RESOLVING, PLAYING, FAILED }

data class PlayerUiState(
    val title: String,
    val phase: PlayerPhase = PlayerPhase.RESOLVING,
    val isPlaying: Boolean = false,
    val ended: Boolean = false,
    val sourceLabel: String? = null,
    val sourceIndex: Int = 0,
    val sourceCount: Int = 0,
    val subtitlesEnabled: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playerFactory: PlayerFactory,
    private val pipeline: PlaybackPipeline,
    private val selector: SourceSelector,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val query: MediaQuery = PlayerRoutes.queryFrom(savedStateHandle)

    /** Vive nel ViewModel: sopravvive a rotazione e ricomposizioni, rilasciato in onCleared. */
    val player: ExoPlayer = playerFactory.create()

    private val _ui = MutableStateFlow(PlayerUiState(title = query.displayTitle()))
    val ui: StateFlow<PlayerUiState> = _ui.asStateFlow()

    private var candidates: List<StreamCandidate> = emptyList()
    private var index = -1
    private var selectJob: Job? = null
    private var preferences = PlaybackPreferences(maxVideoHeight = 1080, audioLanguage = "it", subtitleLanguage = "it")

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _ui.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _ui.update { it.copy(ended = playbackState == Player.STATE_ENDED) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val failed = candidates.getOrNull(index)
            val position = player.currentPosition.coerceAtLeast(0)
            if (failed != null) {
                viewModelScope.launch { selector.reportPlaybackFailure(failed, "player: ${error.errorCodeName}") }
            }
            selectAndPlay(startIndex = index + 1, positionMs = position, reason = "errore ${error.errorCodeName}")
        }
    }

    init {
        player.addListener(listener)
        viewModelScope.launch {
            loadPreferences()
            resolveAndPlay()
        }
    }

    fun retry() {
        viewModelScope.launch { resolveAndPlay() }
    }

    fun togglePlay() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            player.play()
        }
    }

    fun seekBy(deltaMs: Long) {
        val duration = player.duration
        val target = (player.currentPosition + deltaMs).coerceAtLeast(0)
        player.seekTo(if (duration > 0) target.coerceAtMost(duration) else target)
    }

    fun seekToFraction(fraction: Float) {
        val duration = player.duration
        if (duration > 0) player.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
    }

    /** Cambio manuale sorgente, alla stessa posizione. Il candidato scelto viene comunque verificato. */
    fun nextSource() {
        if (candidates.size < 2) return
        val position = player.currentPosition.coerceAtLeast(0)
        val next = if (index + 1 < candidates.size) index + 1 else 0
        selectAndPlay(startIndex = next, positionMs = position, reason = null)
    }

    fun toggleSubtitles() {
        val enabled = !_ui.value.subtitlesEnabled
        val language = preferences.subtitleLanguage ?: preferences.audioLanguage
        playerFactory.setSubtitlesEnabled(player, enabled, language)
        _ui.update { it.copy(subtitlesEnabled = enabled) }
    }

    fun onStop() {
        player.pause()
    }

    override fun onCleared() {
        player.removeListener(listener)
        player.release()
    }

    private suspend fun loadPreferences() {
        try {
            val s = settingsRepository.settings.first()
            preferences = PlaybackPreferences(s.maxQualityHeight, s.audioLanguage, s.subtitleLanguage)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // DataStore illeggibile: restano i default.
        }
        playerFactory.applyPreferences(player, preferences)
        _ui.update { it.copy(subtitlesEnabled = preferences.subtitleLanguage != null) }
    }

    private suspend fun resolveAndPlay() {
        selectJob?.cancel()
        _ui.update { it.copy(phase = PlayerPhase.RESOLVING, error = null) }
        candidates = try {
            pipeline.rankedCandidates(query, preferences.maxVideoHeight)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        if (candidates.isEmpty()) {
            _ui.update { it.copy(phase = PlayerPhase.FAILED, error = "Nessuna sorgente disponibile per questo titolo") }
            return
        }
        index = -1
        selectAndPlay(startIndex = 0, positionMs = 0L, reason = null)
    }

    /** Verifica i candidati da startIndex e avvia il primo raggiungibile alla posizione indicata. */
    private fun selectAndPlay(startIndex: Int, positionMs: Long, reason: String?) {
        selectJob?.cancel()
        if (startIndex >= candidates.size) {
            fail(reason)
            return
        }
        _ui.update { it.copy(phase = PlayerPhase.RESOLVING) }
        selectJob = viewModelScope.launch {
            val selection = selector.selectFrom(candidates, startIndex)
            if (selection == null) {
                fail(reason ?: "nessuna sorgente raggiungibile")
            } else {
                index = selection.index
                play(selection.index, positionMs)
            }
        }
    }

    private fun play(i: Int, startPositionMs: Long) {
        val candidate = candidates[i]
        try {
            playerFactory.prepare(player, candidate, startPositionMs)
            player.playWhenReady = true
            _ui.update {
                it.copy(
                    phase = PlayerPhase.PLAYING,
                    sourceLabel = candidate.describe(i, candidates.size),
                    sourceIndex = i,
                    sourceCount = candidates.size,
                    ended = false,
                )
            }
        } catch (e: Exception) {
            viewModelScope.launch { selector.reportPlaybackFailure(candidate, "preparazione: ${e.message}") }
            selectAndPlay(startIndex = i + 1, positionMs = startPositionMs, reason = "preparazione fallita")
        }
    }

    private fun fail(reason: String?) {
        _ui.update {
            it.copy(
                phase = PlayerPhase.FAILED,
                error = "Nessuna sorgente riproducibile su ${candidates.size}" +
                    (reason?.let { r -> " (ultima causa: $r)" } ?: ""),
            )
        }
    }
}

private fun MediaQuery.displayTitle(): String =
    if (type == MediaType.TV && season != null && episode != null) "$title · S$season E$episode" else title

private fun StreamCandidate.describe(i: Int, total: Int): String = listOfNotNull(
    "Sorgente ${i + 1}/$total",
    label ?: providerId,
    quality.takeIf { it != Quality.UNKNOWN }?.let { "${it.height}p" },
).joinToString(" · ")
