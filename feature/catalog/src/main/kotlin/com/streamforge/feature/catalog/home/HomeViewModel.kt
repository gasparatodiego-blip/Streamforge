package com.streamforge.feature.catalog.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.streamforge.feature.catalog.data.CatalogRepository
import com.streamforge.feature.catalog.data.toUserMessage
import com.streamforge.feature.catalog.model.CatalogItem
import com.streamforge.feature.catalog.model.CatalogRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Error(val message: String) : HomeUiState
    data class Ready(val hero: CatalogItem?, val rows: List<CatalogRow>) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: CatalogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = HomeUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val rows = repository.homeRows()
                val hero = rows.first().items.firstOrNull { it.backdropUrl != null }
                HomeUiState.Ready(hero, rows)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                HomeUiState.Error(e.toUserMessage())
            }
        }
    }
}