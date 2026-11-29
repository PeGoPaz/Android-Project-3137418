package tech.vladr.aegis.ui.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import tech.vladr.aegis.data.Settings
import tech.vladr.aegis.data.SettingsStore
import tech.vladr.aegis.detection.Sensitivity

/**
 * Every setting goes into the DataStore file and comes back. One test: a
 * DataStore file may only have one reader in a process, and Robolectric keeps
 * the process between tests.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SettingsStoreTest {
    @Test
    fun everySettingIsKept() = runBlocking {
        val store = SettingsStore(ApplicationProvider.getApplicationContext<Context>())
        store.setShowHiddenNetworks(false)
        store.setSaveWithoutLocation(false)
        store.setUnsafeNetworkAlerts(false)
        store.setFollowingNotifications(false)
        store.setFollowingSensitivity(Sensitivity.HIGH)
        assertEquals(
            Settings(
                showHiddenNetworks = false,
                saveWithoutLocation = false,
                unsafeNetworkAlerts = false,
                followingNotifications = false,
                followingSensitivity = Sensitivity.HIGH,
            ),
            store.settings.first(),
        )

        store.setShowHiddenNetworks(true)
        store.setSaveWithoutLocation(true)
        store.setUnsafeNetworkAlerts(true)
        store.setFollowingNotifications(true)
        store.setFollowingSensitivity(Sensitivity.NORMAL)
        assertEquals(Settings(), store.settings.first())
    }
}
