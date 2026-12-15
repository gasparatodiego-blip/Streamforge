package com.streamforge.core.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.streamforge.core.network.ApiConfig
import com.streamforge.core.network.interceptor.RetryInterceptor
import com.streamforge.provider.api.StreamCandidate
import com.streamforge.provider.api.StreamFormat
import com.streamforge.provider.api.SubtitleFormat
import com.streamforge.provider.api.SubtitleTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class PlaybackPreferences(
    val maxVideoHeight: Int,
    val audioLanguage: String,
    val subtitleLanguage: String?,
)

@Singleton
class PlayerFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    baseClient: OkHttpClient,
    private val apiConfig: ApiConfig,
) {
    /**
     * Client dedicato al playback: niente RetryInterceptor (ExoPlayer ha già il suo retry,
     * e il Thread.sleep bloccherebbe il thread di caricamento) e niente logging dei segmenti HLS.
     */
    private val playbackClient: OkHttpClient = baseClient.newBuilder()
        .apply {
            interceptors().removeAll {
                it is RetryInterceptor || it.javaClass.simpleName == "HttpLoggingInterceptor"
            }
        }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun create(): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 20_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        return ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setTrackSelector(DefaultTrackSelector(context))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()
    }

    fun applyPreferences(player: ExoPlayer, preferences: PlaybackPreferences) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, preferences.maxVideoHeight)
            .setPreferredAudioLanguage(preferences.audioLanguage)
            .setPreferredTextLanguage(preferences.subtitleLanguage)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, preferences.subtitleLanguage == null)
            .build()
    }

    fun setSubtitlesEnabled(player: ExoPlayer, enabled: Boolean, language: String) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .setPreferredTextLanguage(if (enabled) language else null)
            .setSelectUndeterminedTextLanguage(enabled)
            .build()
    }

    /** Prepara il candidato partendo da startPositionMs: è la base del failover alla stessa posizione. */
    fun prepare(player: ExoPlayer, candidate: StreamCandidate, startPositionMs: Long) {
        val dataSourceFactory = OkHttpDataSource.Factory(playbackClient)
            .setUserAgent(candidate.headers["User-Agent"] ?: apiConfig.userAgent)
            .setDefaultRequestProperties(candidate.headers - "User-Agent")

        val mediaItem = MediaItem.Builder()
            .setUri(candidate.url)
            .setMimeType(
                when (candidate.format) {
                    StreamFormat.HLS -> MimeTypes.APPLICATION_M3U8
                    StreamFormat.MP4 -> MimeTypes.VIDEO_MP4
                    StreamFormat.DASH -> MimeTypes.APPLICATION_MPD
                },
            )
            .setSubtitleConfigurations(candidate.subtitles.map { it.toConfiguration() })
            .build()

        val source = DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(mediaItem)
        player.setMediaSource(source, startPositionMs.coerceAtLeast(0))
        player.prepare()
    }

    private fun SubtitleTrack.toConfiguration(): MediaItem.SubtitleConfiguration =
        MediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
            .setMimeType(
                when (format) {
                    SubtitleFormat.VTT -> MimeTypes.TEXT_VTT
                    SubtitleFormat.SRT -> MimeTypes.APPLICATION_SUBRIP
                    SubtitleFormat.ASS -> MimeTypes.TEXT_SSA
                },
            )
            .setLanguage(language)
            .setLabel(label)
            .build()
}
