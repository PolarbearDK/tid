package app.tid.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Customer::class, Entry::class], version = 2, exportSchema = false)
abstract class TidDatabase : RoomDatabase() {
    abstract fun dao(): TidDao

    companion object {
        /** v2: rounding removed, so the per-entry `granularity` column is dropped. Times are kept as-is. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE `entries_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`uuid` TEXT NOT NULL, `customerId` INTEGER NOT NULL, `description` TEXT NOT NULL, " +
                        "`startMs` INTEGER NOT NULL, `endMs` INTEGER, `autoStopped` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `entries_new` (`id`, `uuid`, `customerId`, `description`, `startMs`, `endMs`, `autoStopped`) " +
                        "SELECT `id`, `uuid`, `customerId`, `description`, `startMs`, `endMs`, `autoStopped` FROM `entries`"
                )
                db.execSQL("DROP TABLE `entries`")
                db.execSQL("ALTER TABLE `entries_new` RENAME TO `entries`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_customerId` ON `entries` (`customerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_startMs` ON `entries` (`startMs`)")
            }
        }
    }
}
