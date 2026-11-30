package app.tid

import android.app.Application
import androidx.room.Room
import app.tid.data.TidDatabase
import app.tid.domain.Tracker
import app.tid.notify.RunningNotification

class TidApp : Application() {
    lateinit var db: TidDatabase
        private set
    lateinit var tracker: Tracker
        private set

    override fun onCreate() {
        super.onCreate()
        db = Room.databaseBuilder(this, TidDatabase::class.java, "tid.db")
            .addMigrations(TidDatabase.MIGRATION_1_2)
            .build()
        tracker = Tracker(this, db.dao())
        RunningNotification.createChannel(this)
    }
}
