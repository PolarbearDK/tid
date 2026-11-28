package app.tid

import android.app.Application
import androidx.room.Room
import app.tid.data.Settings
import app.tid.data.TidDatabase
import app.tid.domain.Tracker
import app.tid.notify.RunningNotification

class TidApp : Application() {
    lateinit var db: TidDatabase
        private set
    lateinit var settings: Settings
        private set
    lateinit var tracker: Tracker
        private set

    override fun onCreate() {
        super.onCreate()
        db = Room.databaseBuilder(this, TidDatabase::class.java, "tid.db").build()
        settings = Settings(this)
        tracker = Tracker(this, db.dao(), settings)
        RunningNotification.createChannel(this)
    }
}
