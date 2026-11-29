package tech.vladr.aegis.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's SQLite database. Room writes the code behind the DAOs while the
 * app is built, and checks every query against these tables.
 *
 * Each version's tables are kept in app/schemas. Room writes both migrations
 * itself, as neither needs anything from the rows already there:
 * - version 2 adds the tracker kind of a Bluetooth device, a column that may be empty;
 * - version 3 swaps the sighting index on deviceId for one on (deviceId, timestamp).
 */
@Database(
    entities = [Device::class, Sighting::class, Alert::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class AegisDatabase : RoomDatabase() {
    abstract fun devices(): DeviceDao
    abstract fun sightings(): SightingDao
    abstract fun alerts(): AlertDao

    companion object {
        fun create(context: Context): AegisDatabase =
            Room.databaseBuilder(context, AegisDatabase::class.java, "aegis.db").build()
    }
}
