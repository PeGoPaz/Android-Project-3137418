package tech.vladr.aegis.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.vladr.aegis.data.Sighting

class SignalChartTest {
    private val hour = 3_600_000L

    private fun seen(rssi: Int, at: Long) = Sighting(deviceId = 1, latitude = null, longitude = null, accuracy = null, rssi = rssi, timestamp = at)

    @Test
    fun timeRunsLeftToRightByWhenNotByCount() {
        // Two sightings an hour apart, then one nine hours later: the gap shows.
        val xs = chartPoints(listOf(seen(-70, 10 * hour), seen(-70, 0), seen(-70, hour))).map { it.x }
        assertEquals(listOf(0f, 0.1f, 1f), xs)
    }

    @Test
    fun strongerIsHigher() {
        val ys = chartPoints(listOf(seen(-100, 0), seen(-65, hour), seen(-30, 2 * hour))).map { it.y }
        assertEquals(listOf(0f, 0.5f, 1f), ys)
    }

    @Test
    fun signalsBeyondTheChartSitOnItsEdge() {
        val ys = chartPoints(listOf(seen(-110, 0), seen(-20, hour))).map { it.y }
        assertEquals(listOf(0f, 1f), ys)
    }

    @Test
    fun oneSightingSitsInTheMiddleAndNoneDrawNothing() {
        assertEquals(listOf(ChartPoint(0.5f, 0.5f)), chartPoints(listOf(seen(-65, 0))))
        assertTrue(chartPoints(emptyList()).isEmpty())
    }

    @Test
    fun clearingSaysWhatGoesAndWhatStays() {
        assertTrue(clearWarning(1).startsWith("Its one sighting goes"))
        assertTrue(clearWarning(7).startsWith("All 7 sightings go"))
        assertTrue("cannot be undone" in clearWarning(7))
    }
}
