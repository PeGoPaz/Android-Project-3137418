package tech.vladr.aegis.ui.settings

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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import tech.vladr.aegis.data.AegisDatabase
import tech.vladr.aegis.data.AegisRepository
import tech.vladr.aegis.data.Device
import tech.vladr.aegis.data.DeviceStatus

/** Adding, renaming, forgetting and deleting your own devices, on a real in-memory database. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class TrustedDevicesViewModelTest {
    private lateinit var db: AegisDatabase
    private lateinit var repository: AegisRepository
    private lateinit var viewModel: TrustedDevicesViewModel

    @Before
    fun open() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AegisDatabase::class.java).build()
        repository = AegisRepository(db)
        viewModel = TrustedDevicesViewModel(repository) { 1_000L }
    }

    @After
    fun close() {
        db.close()
        Dispatchers.resetMain()
    }

    /** The list once it shows what [ready] waits for. */
    private fun devicesWhen(ready: (List<Device>) -> Boolean): List<Device> = runBlocking {
        withTimeout(5_000) { viewModel.devices.first { it != null && ready(it) }!! }
    }

    @Test
    fun anAddressTypedAnyWayIsStoredOneWay() = runBlocking {
        viewModel.add("C4-11-22-33-44-55", "Earbuds", DeviceStatus.TRUSTED).join()
        val earbuds = devicesWhen { it.isNotEmpty() }.single()
        assertEquals("c4:11:22:33:44:55", earbuds.address)
        assertEquals(DeviceStatus.TRUSTED, earbuds.status)
    }

    @Test
    fun renamedForgottenAndDeleted() = runBlocking {
        viewModel.add("c4:11:22:33:44:55", "Earbuds", DeviceStatus.TRUSTED).join()
        viewModel.add("a4:5e:60:00:00:03", "Router", DeviceStatus.HOME).join()
        val earbuds = devicesWhen { it.size == 2 }.first { it.name == "Earbuds" }

        viewModel.rename(earbuds.id, "Pixel Buds").join()
        assertEquals("Pixel Buds", devicesWhen { list -> list.any { it.customName == "Pixel Buds" } }.first { it.id == earbuds.id }.displayName)

        // Forgotten: no longer yours, but still known, with its history.
        viewModel.forget(earbuds.id).join()
        assertEquals(listOf("Router"), devicesWhen { it.size == 1 }.map { it.displayName })
        assertEquals(DeviceStatus.UNKNOWN, db.devices().findByAddress("c4:11:22:33:44:55")!!.status)

        val router = devicesWhen { it.size == 1 }.single()
        viewModel.delete(router.id).join()
        devicesWhen { it.isEmpty() }
        assertEquals(null, db.devices().findByAddress("a4:5e:60:00:00:03"))
    }
}
