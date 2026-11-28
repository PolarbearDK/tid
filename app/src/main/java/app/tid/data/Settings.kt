package app.tid.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _granularity = MutableStateFlow(prefs.getInt(KEY_GRANULARITY, 15))

    /** Rounding granularity in minutes for newly stopped / edited entries. */
    val granularity: StateFlow<Int> = _granularity

    fun setGranularity(minutes: Int) {
        prefs.edit().putInt(KEY_GRANULARITY, minutes).apply()
        _granularity.value = minutes
    }

    companion object {
        private const val KEY_GRANULARITY = "granularity"

        /** Divisors of 60 so snapping lines up with the clock. */
        val GRANULARITY_OPTIONS = listOf(1, 5, 10, 15, 20, 30, 60)
    }
}
