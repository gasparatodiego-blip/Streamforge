package com.streamforge.feature.catalog.browse

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamforge.feature.catalog.data.CatalogRepository
import com.streamforge.feature.catalog.data.toUserMessage
import com.streamforge.feature.catalog.model.CatalogItem
import com.streamforge.feature.catalog.model.CatalogType
import com.streamforge.feature.catalog.model.Genre
import com.streamforge.feature.catalog.model.SortOption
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

data class BrowseUiState(
    val type: CatalogType,
    val genres: List<Genre> = emptyList(),
    val selectedGenreId: Int? = null,
    val sort: SortOption = SortOption.POPULAR,
    val items: List<CatalogItem> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 1,
    val loading: Boolean = false,
    val error: String? = null,
) {
    val canLoadMore: Boolean get() = !loading && page < totalPages
}

@HiltViewModel
class BrowseViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: CatalogRepository,
) : ViewModel() {

    private val type = CatalogType.fromPath(savedStateHandle.get<String>(CatalogRoutes.ARG_TYPE))
    private val _state = MutableStateFlow(BrowseUiState(type = type))
    val state: StateFlow<BrowseUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            val genres = try {
                repository.genres(type)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            _state.update { it.copy(genres = genres) }
        }
        reload()
    }

    fun selectSort(sort: SortOption) {
        if (sort == _state.value.sort) return
        _state.update { it.copy(sort = sort) }
        reload()
    }

    fun selectGenre(genreId: Int?) {
        if (genreId == _state.value.selectedGenreId) return
        _state.update { it.copy(selectedGenreId = genreId) }
        reload()
    }

    fun reload() {
        loadJob?.cancel()
        _state.update { it.copy(items = emptyList(), page = 0, totalPages = 1, error = null, loading = false) }
        loadNext()
    }

    fun loadMore() {
        if (_state.value.canLoadMore) loadNext()
    }

    private fun loadNext() {
        val snapshot = _state.value
        _state.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val page = repository.browse(snapshot.type, snapshot.sort, snapshot.selectedGenreId, snapshot.page + 1)
                _state.update {
                    it.copy(
                        items = (it.items + page.items).distinctBy { item -> item.id },
                        page = page.page,
                        totalPages = page.totalPages,
                        loading = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }
}