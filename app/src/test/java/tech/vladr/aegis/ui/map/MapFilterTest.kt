package tech.vladr.aegis.ui.map

import org.junit.Assert.assertEquals
import org.junit.Test
import tech.vladr.aegis.ble.TrackerKind
import tech.vladr.aegis.data.Device
import tech.vladr.aegis.data.DeviceKind
import tech.vladr.aegis.data.Sighting

class MapFilterTest {
    private val hour = 3_600_000L
    private val now = 1_000 * hour

    private val router = Device(id = 1, address = "a4:5e:60:00:00:01", name = "Cafe", kind = DeviceKind.WIFI_AP, firstSeen = 0, lastSeen = 0)
    private val watch = Device(id = 2, address = "c4:11:22:33:44:55", name = "Watch", kind = DeviceKind.BLE, firstSeen = 0, lastSeen = 0)
    private val airtag = Device(id = 3, address = "de:ad:be:ef:00:01", name = "", kind = DeviceKind.BLE, tracker = TrackerKind.AIRTAG, firstSeen = 0, lastSeen = 0)
    private val all = listOf(router, watch, airtag)

    private fun seen(device: Device, hoursAgo: Long) =
        Sighting(deviceId = device.id, latitude = 53.34, longitude = -6.26, accuracy = 10f, rssi = -60, timestamp = now - hoursAgo * hour)

    private val sightings = listOf(seen(router, 1), seen(watch, 30), seen(airtag, 200))

    private fun ids(filter: MapFilter) = applyFilter(all, sightings, filter, now).devices.map { it.id }

    @Test
    fun everythingAtFirst() {
        val shown = applyFilter(all, sightings, MapFilter(), now)
        assertEquals(all, shown.devices)
        assertEquals(sightings, shown.sightings)
    }

    @Test
    fun byKind() {
        assertEquals(listOf(1L), ids(MapFilter(kind = KindFilter.WIFI)))
        assertEquals(listOf(2L, 3L), ids(MapFilter(kind = KindFilter.BLUETOOTH)))
        assertEquals(listOf(3L), ids(MapFilter(kind = KindFilter.TRACKERS)))
    }

    @Test
    fun byPeriodTheSightingsAreCut() {
        assertEquals(listOf(1L), applyFilter(all, sightings, MapFilter(period = Period.DAY), now).sightings.map { it.deviceId })
        assertEquals(listOf(1L, 2L), applyFilter(all, sightings, MapFilter(period = Period.WEEK), now).sightings.map { it.deviceId })
    }

    @Test
    fun aDeviceWithNothingInThePeriodIsNotPlaced() {
        val shown = applyFilter(all, sightings, MapFilter(period = Period.DAY), now)
        assertEquals(listOf(1L), placeDevices(shown.devices, shown.sightings).map { it.deviceId })
    }

    @Test
    fun bothAtOnce() {
        val shown = applyFilter(all, sightings, MapFilter(kind = KindFilter.TRACKERS, period = Period.WEEK), now)
        assertEquals(emptyList<DeviceMarker>(), placeDevices(shown.devices, shown.sightings))
    }

    @Test
    fun countsInWords() {
        assertEquals("1 device", devices(1))
        assertEquals("12 devices", devices(12))
    }
}
