package tech.vladr.aegis.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** The app's SQLite database. */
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
