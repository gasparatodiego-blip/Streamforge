package com.streamforge.feature.catalog.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamforge.core.db.dao.UserLinkDao
import com.streamforge.core.db.entity.UserLinkEntity
import com.streamforge.feature.catalog.data.CatalogRepository
import com.streamforge.feature.catalog.data.toUserMessage
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.Episode
import com.streamforge.feature.catalog.model.LinkTarget
import com.streamforge.feature.catalog.model.PlayRequest
import com.streamforge.feature.catalog.model.TitleDetail
import com.streamforge.feature.catalog.navigation.CatalogRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val detail: TitleDetail? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val selectedSeason: Int? = null,
    val episodes: List<Episode> = emptyList(),
    val episodesLoading: Boolean = false,
    val episodesError: String? = null,
    /** Coppie (stagione, episodio) con un link salvato. Per i film: (0, 0). */
    val links: Set<Pair<Int, Int>> = emptySet(),
) {
    fun hasLink(season: Int?, episode: Int?): Boolean = Pair(season ?: 0, episode ?: 0) in links
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: CatalogRepository,
    private val userLinkDao: UserLinkDao,
) : ViewModel() {

    private val type = CatalogType.fromPath(savedStateHandle.get<String>(CatalogRoutes.ARG_TYPE))
    private val id: Int = checkNotNull(savedStateHandle.get<Int>(CatalogRoutes.ARG_ID)) { "id mancante" }

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()
    private var seasonJob: Job? = null

    init {
        load()
        observeLinks()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val detail = repository.detail(type, id)
                _state.update { it.copy(detail = detail, loading = false) }
                detail.seasons.firstOrNull()?.let { selectSeason(it.number) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }

    fun selectSeason(season: Int) {
        val current = _state.value
        if (current.selectedSeason == season && current.episodes.isNotEmpty()) return
        seasonJob?.cancel()
        _state.update { it.copy(selectedSeason = season, episodes = emptyList(), episodesLoading = true, episodesError = null) }
        seasonJob = viewModelScope.launch {
            try {
                val episodes = repository.season(id, season)
                _state.update { it.copy(episodes = episodes, episodesLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(episodesLoading = false, episodesError = e.toUserMessage()) }
            }
        }
    }

    fun playRequest(season: Int?, episode: Int?): PlayRequest? {
        val d = _state.value.detail ?: return null
        return PlayRequest(
            tmdbId = d.id,
            type = d.type,
            title = d.title,
            originalTitle = d.originalTitle,
            year = d.year,
            imdbId = d.imdbId,
            season = season,
            episode = episode,
        )
    }

    fun linkTarget(season: Int?, episode: Int?): LinkTarget? {
        val d = _state.value.detail ?: return null
        return LinkTarget(type = d.type, tmdbId = d.id, title = d.title, season = season, episode = episode)
    }

    private fun observeLinks() {
        val mediaType = if (type == CatalogType.MOVIE) UserLinkEntity.TYPE_MOVIE else UserLinkEntity.TYPE_TV
        viewModelScope.launch {
            userLinkDao.observeForTitle(id, mediaType).collect { list ->
                _state.update { it.copy(links = list.map { link -> Pair(link.season, link.episode) }.toSet()) }
            }
        }
    }
}
