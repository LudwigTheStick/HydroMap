package lt.mipt.hydromap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lt.mipt.hydromap.data.HydroRepository
import lt.mipt.hydromap.data.Station
import lt.mipt.hydromap.data.StationFilter
import lt.mipt.hydromap.data.StationSummary

data class MapUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val all: List<Station> = emptyList(),
    val waterBodies: List<Pair<String, Int>> = emptyList(),
    val waterBody: String? = null,
    val query: String = "",
) {
    val visible: List<Station> get() = StationFilter.filter(all, waterBody, query)
}

sealed interface DetailState {
    data object Hidden : DetailState
    data class Loading(val station: Station) : DetailState
    data class Loaded(val summary: StationSummary) : DetailState
    data class Failed(val station: Station, val message: String) : DetailState
}

/** Laiko būseną per ekrano pasukimus; Activity tik atvaizduoja StateFlow. */
class MapViewModel(private val repo: HydroRepository) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private val _detail = MutableStateFlow<DetailState>(DetailState.Hidden)
    val detail: StateFlow<DetailState> = _detail.asStateFlow()

    private var detailJob: Job? = null

    init { load() }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val stations = repo.stations()
                _state.update {
                    it.copy(loading = false, all = stations, waterBodies = StationFilter.waterBodies(stations))
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.localizedMessage ?: e.javaClass.simpleName) }
            }
        }
    }

    fun setWaterBody(name: String?) = _state.update { it.copy(waterBody = name) }
    fun setQuery(q: String) = _state.update { it.copy(query = q) }

    fun select(station: Station) {
        detailJob?.cancel()
        _detail.value = DetailState.Loading(station)
        detailJob = viewModelScope.launch {
            _detail.value = try {
                DetailState.Loaded(repo.summary(station))
            } catch (e: Exception) {
                DetailState.Failed(station, e.localizedMessage ?: e.javaClass.simpleName)
            }
        }
    }

    fun clearSelection() {
        detailJob?.cancel()
        _detail.value = DetailState.Hidden
    }

    class Factory(private val repo: HydroRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MapViewModel(repo) as T
    }
}
