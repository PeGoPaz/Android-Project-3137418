package tech.vladr.aegis.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.sin
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MotionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val sensors = context.getSystemService(SensorManager::class.java)

    private val still = List(WINDOW) { 9.81f + if (it % 2 == 0) 0.05f else -0.05f }
    private val walking = List(WINDOW) { 9.81f + 2.5f * sin(it * 1.3f) }

    @Test
    fun standingStillIsNotMoving() {
        assertFalse(isMoving(still))
    }

    @Test
    fun walkingIsMoving() {
        assertTrue(isMoving(walking))
    }

    @Test
    fun tooFewReadingsSayNothing() {
        assertFalse(isMoving(walking.take(WINDOW - 1)))
    }

    @Test
    fun magnitudeOfGravity() {
        assertEquals(9.81f, magnitude(0f, 0f, 9.81f), 0.001f)
        assertEquals(5f, magnitude(3f, 4f, 0f), 0.001f)
    }

    @Test
    fun withoutTheSensorThereIsNothing() = runTest {
        assertEquals(emptyList<Boolean>(), Motion(context).moving().toList())
    }

    @Test
    fun readingsBecomeStillThenWalkingAndTheSensorStops() = runTest {
        val shadow = shadowOf(sensors)
        shadow.addSensor(ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER))
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val received = mutableListOf<Boolean>()
        val listening = launch(UnconfinedTestDispatcher(testScheduler)) { Motion(context).moving().collect { received += it } }

        (still + walking).forEach { shadow.sendSensorEventToListeners(SensorEventBuilder.newBuilder(sensor, floatArrayOf(0f, 0f, it)).build()) }
        assertEquals(listOf(false, true), received)

        listening.cancel()
        assertTrue("the sensor is still on", shadow.listeners.isEmpty())
    }
}
