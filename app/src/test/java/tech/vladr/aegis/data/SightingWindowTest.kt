package tech.vladr.aegis.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The following check's query: only the hours it needs, found through the (deviceId, timestamp) index. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SightingWindowTest {
    private lateinit var db: AegisDatabase
    private val hour = 3_600_000L

    @Before
    fun open(): Unit = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AegisDatabase::class.java).build()
        for (id in 1L..2L) {
            db.devices().insert(Device(id = id, address = "de:ad:be:ef:00:0$id", name = "", kind = DeviceKind.BLE, firstSeen = 0, lastSeen = 0))
        }
        // Device 1 seen every hour for two days; device 2 once, recently.
        for (h in 0L until 48L) db.sightings().insert(Sighting(deviceId = 1, latitude = 53.34, longitude = -6.26, accuracy = 10f, rssi = -70, timestamp = h * hour))
        db.sightings().insert(Sighting(deviceId = 2, latitude = 53.34, longitude = -6.26, accuracy = 10f, rssi = -60, timestamp = 47 * hour))
        Unit
    }

    @After
    fun close() = db.close()

    @Test
    fun onlyThatDeviceFromThenOnOldestFirst() = runBlocking {
        val recent = db.sightings().forDeviceSince(deviceId = 1, since = 36 * hour)
        assertEquals((36L until 48L).map { it * hour }, recent.map { it.timestamp })
        assertTrue(recent.all { it.deviceId == 1L })
    }

    @Test
    fun sqliteUsesTheIndexRatherThanReadingEveryRow() {
        val plan = db.openHelper.readableDatabase
            .query("EXPLAIN QUERY PLAN SELECT * FROM sighting WHERE deviceId = 1 AND timestamp >= 0 ORDER BY timestamp")
            .use { rows -> buildString { while (rows.moveToNext()) append(rows.getString(rows.getColumnIndexOrThrow("detail"))).append('\n') } }
        assertTrue(plan, "index_sighting_deviceId_timestamp" in plan)
        assertTrue("no sort step needed: the index is already in time order\n$plan", "TEMP B-TREE" !in plan)
    }
}
