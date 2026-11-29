package tech.vladr.aegis.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import tech.vladr.aegis.AegisApplication
import tech.vladr.aegis.data.AegisRepository

data class MapUiState(
    val route: List<MapPoint> = emptyList(),
    val markers: List<DeviceMarker> = emptyList(),
    val loaded: Boolean = false,
    val filter: MapFilter = MapFilter(),
    /** Whether anything at all has been saved with a place, filtered or not: an empty map means "scan first" only then. */
    val anything: Boolean = false,
)

/**
 * The route and the markers, redrawn whenever a scan is saved, a status
 * changes or a filter is chosen. The filter is state of this screen only, in
 * a MutableStateFlow: the database is not asked again, the same rows are just
 * cut differently.
 */
class MapViewModel(repository: AegisRepository, private val clock: () -> Long = System::currentTimeMillis) : ViewModel() {
    private val filter = MutableStateFlow(MapFilter())

    val state: StateFlow<MapUiState> = combine(repository.devices(), repository.locatedSightings(), filter) { devices, sightings, filter ->
        val shown = applyFilter(devices, sightings, filter, clock())
        MapUiState(
            route = route(shown.sightings),
            markers = placeDevices(shown.devices, shown.sightings),
            loaded = true,
            filter = filter,
            anything = sightings.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapUiState())

    fun showKind(kind: KindFilter) = filter.update { it.copy(kind = kind) }

    fun showPeriod(period: Period) = filter.update { it.copy(period = period) }

    companion object {
        val Factory = viewModelFactory {
            initializer { MapViewModel((this[APPLICATION_KEY] as AegisApplication).repository) }
        }
    }
}
