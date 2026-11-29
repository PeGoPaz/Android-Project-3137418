package tech.vladr.aegis.ui.map

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import tech.vladr.aegis.ble.BleDevice
import tech.vladr.aegis.ble.Tracker
import tech.vladr.aegis.ble.TrackerKind
import tech.vladr.aegis.data.AegisDatabase
import tech.vladr.aegis.data.AegisRepository
import tech.vladr.aegis.data.Security
import tech.vladr.aegis.scan.WifiNetwork
import tech.vladr.aegis.sensors.Fix

/** The map's state from a real in-memory database, and what the filters do to it. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MapViewModelTest {
    private val hour = 3_600_000L
    private val now = 1_000 * hour
    private lateinit var db: AegisDatabase
    private lateinit var viewModel: MapViewModel

    @Before
    fun open() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AegisDatabase::class.java).build()
        val repository = AegisRepository(db)
        // A cafe's network two days ago, and an AirTag an hour ago.
        repository.saveScan(listOf(WifiNetwork("Cafe", "a4:5e:60:00:00:01", Security.WPA2, rssi = -60, frequencyMhz = 2412)), Fix(53.3438, -6.2546, 9f), time = now - 48 * hour)
        repository.saveBluetooth(listOf(BleDevice("de:ad:be:ef:00:01", "", -67, Tracker(TrackerKind.AIRTAG))), Fix(53.3445, -6.2590, 12f), time = now - hour)
        viewModel = MapViewModel(repository) { now }
    }

    @After
    fun close() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun stateWith(filter: MapFilter): MapUiState = runBlocking {
        withTimeout(5_000) { viewModel.state.first { it.loaded && it.filter == filter } }
    }

    private fun names(state: MapUiState) = state.markers.map { it.name }.sorted()

    @Test
    fun everythingAtFirst() {
        val state = stateWith(MapFilter())
        assertEquals(listOf("AirTag", "Cafe"), names(state))
        assertEquals(2, state.route.size)
    }

    @Test
    fun onlyTrackers() {
        viewModel.showKind(KindFilter.TRACKERS)
        assertEquals(listOf("AirTag"), names(stateWith(MapFilter(kind = KindFilter.TRACKERS))))
    }

    @Test
    fun onlyTheLastDay() {
        viewModel.showPeriod(Period.DAY)
        val state = stateWith(MapFilter(period = Period.DAY))
        assertEquals(listOf("AirTag"), names(state))
        assertEquals(1, state.route.size)
    }

    @Test
    fun nothingLeftIsStillAMapNotTheFirstScanHint() {
        viewModel.showKind(KindFilter.WIFI)
        viewModel.showPeriod(Period.DAY)
        val state = stateWith(MapFilter(KindFilter.WIFI, Period.DAY))
        assertTrue(state.markers.isEmpty())
        assertTrue(state.anything)
    }
}
