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
import javax.inject.Inject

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
        when (val result = LinkValidator.validate(s.url, s.format)) {
            is LinkValidation.Invalid -> _state.update { it.copy(error = result.message) }
            is LinkValidation.Valid -> viewModelScope.launch {
                dao.upsert(
                    UserLinkEntity(
                        tmdbId = tmdbId,
                        mediaType = mediaType,
                        season = season,
                        episode = episode,
                        url = result.url,
                        format = result.format,
                        label = s.label.trim().takeIf { it.isNotEmpty() },
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
                _state.update { it.copy(done = true) }
            }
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
}
