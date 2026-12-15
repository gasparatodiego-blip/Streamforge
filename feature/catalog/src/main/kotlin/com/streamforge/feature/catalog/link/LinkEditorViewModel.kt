package com.streamforge.feature.catalog.link

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamforge.core.db.dao.UserLinkDao
import com.streamforge.core.db.entity.UserLinkEntity
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.navigation.CatalogRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject

enum class LinkFormatChoice(val label: String) {
    AUTO("Automatico"),
    HLS("HLS (.m3u8)"),
    PROGRESSIVE("File video (.mp4, .mkv)"),
}

data class LinkEditorUiState(
    val heading: String,
    val url: String = "",
    val label: String = "",
    val format: LinkFormatChoice = LinkFormatChoice.AUTO,
    val hasExisting: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
    val done: Boolean = false,
)

@HiltViewModel
class LinkEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dao: UserLinkDao,
) : ViewModel() {

    private val type = CatalogType.fromPath(savedStateHandle.get<String>(CatalogRoutes.ARG_TYPE))
    private val tmdbId: Int = checkNotNull(savedStateHandle.get<Int>(CatalogRoutes.ARG_ID)) { "id mancante" }
    private val season: Int = if (type == CatalogType.TV) savedStateHandle.get<Int>(CatalogRoutes.ARG_SEASON) ?: 0 else 0
    private val episode: Int = if (type == CatalogType.TV) savedStateHandle.get<Int>(CatalogRoutes.ARG_EPISODE) ?: 0 else 0
    private val mediaType = if (type == CatalogType.MOVIE) UserLinkEntity.TYPE_MOVIE else UserLinkEntity.TYPE_TV

    private val _state = MutableStateFlow(
        LinkEditorUiState(heading = heading(savedStateHandle.get<String>(CatalogRoutes.ARG_TITLE).orEmpty())),
    )
    val state: StateFlow<LinkEditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = dao.get(tmdbId, mediaType, season, episode)
            _state.update {
                if (existing == null) {
                    it.copy(loading = false)
                } else {
                    it.copy(
                        url = existing.url,
                        label = existing.label.orEmpty(),
                        format = if (existing.format == UserLinkEntity.FORMAT_HLS) LinkFormatChoice.HLS else LinkFormatChoice.PROGRESSIVE,
                        hasExisting = true,
                        loading = false,
                    )
                }
            }
        }
    }

    fun onUrlChange(value: String) = _state.update { it.copy(url = value, error = null) }
    fun onLabelChange(value: String) = _state.update { it.copy(label = value) }
    fun onFormatChange(value: LinkFormatChoice) = _state.update { it.copy(format = value, error = null) }

    fun save() {
        val s = _state.value
        val url = s.url.trim()
        val parsed = url.toHttpUrlOrNull()
        if (parsed == null) {
            _state.update { it.copy(error = "URL non valido: deve iniziare con http:// o https://") }
            return
        }
        val path = parsed.encodedPath.lowercase()
        if (path.endsWith(".mpd")) {
            _state.update { it.copy(error = "DASH (.mpd) non è supportato: usa un link HLS o un file video") }
            return
        }
        val format = when (s.format) {
            LinkFormatChoice.HLS -> UserLinkEntity.FORMAT_HLS
            LinkFormatChoice.PROGRESSIVE -> UserLinkEntity.FORMAT_PROGRESSIVE
            LinkFormatChoice.AUTO -> when {
                path.endsWith(".m3u8") -> UserLinkEntity.FORMAT_HLS
                PROGRESSIVE_EXTENSIONS.any { path.endsWith(it) } -> UserLinkEntity.FORMAT_PROGRESSIVE
                else -> null
            }
        }
        if (format == null) {
            _state.update { it.copy(error = "Non riesco a capire il formato dall'URL: scegli HLS o File video") }
            return
        }
        viewModelScope.launch {
            dao.upsert(
                UserLinkEntity(
                    tmdbId = tmdbId,
                    mediaType = mediaType,
                    season = season,
                    episode = episode,
                    url = url,
                    format = format,
                    label = s.label.trim().takeIf { it.isNotEmpty() },
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            dao.delete(tmdbId, mediaType, season, episode)
            _state.update { it.copy(done = true) }
        }
    }

    private fun heading(title: String): String =
        if (type == CatalogType.TV) "$title · S$season E$episode" else title

    private companion object {
        val PROGRESSIVE_EXTENSIONS = listOf(".mp4", ".m4v", ".mkv", ".webm", ".mov")
    }
}
