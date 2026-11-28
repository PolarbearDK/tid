package app.tid.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Customer::class, Entry::class], version = 1, exportSchema = false)
abstract class TidDatabase : RoomDatabase() {
    abstract fun dao(): TidDao
}
