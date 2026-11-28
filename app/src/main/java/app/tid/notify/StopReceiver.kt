package app.tid.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.tid.TidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** "Stop now" action in the running notification. */
class StopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as TidApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.tracker.stop(System.currentTimeMillis())
            } finally {
                pending.finish()
            }
        }
    }
}
