package app.tid.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.tid.TidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Auto-stops the running task shortly after midnight. The alarm is inexact (no special
 * permission needed); the end time is always set to 23:59 of the start day regardless of
 * when it fires, and the app also checks on every resume.
 */
class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as TidApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.tracker.onAppResumed()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun schedule(context: Context) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val nextMidnight = LocalDate.now().plusDays(1)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 5_000
            val intent = PendingIntent.getBroadcast(
                context, 2, Intent(context, MidnightReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnight, intent)
        }
    }
}
