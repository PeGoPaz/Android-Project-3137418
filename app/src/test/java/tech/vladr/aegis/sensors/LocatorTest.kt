package tech.vladr.aegis.sensors

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Where the phone is, against Robolectric's location manager. GPS and the
 * network provider are off here, so only the last known location can answer.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class LocatorTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val locations = shadowOf(app.getSystemService(LocationManager::class.java))
    private val now = 1_795_037_400_000L
    private val minute = 60_000L

    @Before
    fun providersOff() {
        locations.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        locations.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
    }

    private fun lastKnown(provider: String, minutesAgo: Long, accuracy: Float? = 15f) {
        val location = Location(provider).apply {
            latitude = 53.3438
            longitude = -6.2546
            time = now - minutesAgo * minute
            accuracy?.let { this.accuracy = it }
        }
        locations.setLastKnownLocation(provider, location)
    }

    @Test
    fun withoutThePermissionThereIsNoFix() = runBlocking {
        shadowOf(app).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        lastKnown(LocationManager.GPS_PROVIDER, minutesAgo = 1)
        assertNull(Locator(app) { now }.current())
    }

    @Test
    fun aRecentLastKnownLocationIsUsed() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        lastKnown(LocationManager.GPS_PROVIDER, minutesAgo = 1)
        assertEquals(Fix(53.3438, -6.2546, 15f), Locator(app) { now }.current())
    }

    @Test
    fun anOldOneIsNot() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        lastKnown(LocationManager.GPS_PROVIDER, minutesAgo = 5)
        assertNull(Locator(app) { now }.current())
    }

    @Test
    fun theNewestProviderWins() = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        lastKnown(LocationManager.GPS_PROVIDER, minutesAgo = 1, accuracy = 8f)
        lastKnown(LocationManager.NETWORK_PROVIDER, minutesAgo = 0, accuracy = 60f)
        assertEquals(60f, Locator(app) { now }.current()?.accuracyMetres)
    }
}
