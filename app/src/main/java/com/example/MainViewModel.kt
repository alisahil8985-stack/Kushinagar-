package com.example

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class WorldUiState(
    val isLoadingPage: Boolean = true,
    val hasLoadError: Boolean = false,
    val mapSource: String = "geojson",
    val roadCount: Int = 0,
    val buildingCount: Int = 0,
    val statusLabel: String = "Local GeoJSON",
    val showControlsSheet: Boolean = false,
    val isLandscapeLocked: Boolean = false,
)

class MainViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(WorldUiState())
    val uiState: StateFlow<WorldUiState> = _uiState.asStateFlow()

    fun onPageFinished() {
        _uiState.update { it.copy(isLoadingPage = false, hasLoadError = false) }
    }

    fun onPageError() {
        _uiState.update { it.copy(isLoadingPage = false, hasLoadError = true) }
    }

    fun onRetryRequested() {
        _uiState.update { it.copy(isLoadingPage = true, hasLoadError = false) }
    }

    fun onWorldStatusUpdate(source: String, roads: Int, buildings: Int, statusText: String) {
        _uiState.update {
            it.copy(
                mapSource = source,
                roadCount = roads,
                buildingCount = buildings,
                statusLabel = statusText,
            )
        }
    }

    fun setControlsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showControlsSheet = visible) }
    }

    fun toggleLandscapeLocked(): Boolean {
        var next = false
        _uiState.update {
            next = !it.isLandscapeLocked
            it.copy(isLandscapeLocked = next)
        }
        return next
    }
}
