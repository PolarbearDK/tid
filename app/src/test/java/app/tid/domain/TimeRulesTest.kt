package app.tid.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TimeRulesTest {
    private val utc = ZoneId.of("UTC")
    private fun t(h: Int, m: Int) = LocalDateTime.of(2026, 11, 27, h, m)

    @Test
    fun rawMinutesIsUnrounded() {
        val start = TimeRules.toMs(t(10, 0), utc)
        assertEquals(5, TimeRules.rawMinutes(start, TimeRules.toMs(t(10, 5), utc)))
        assertEquals(67, TimeRules.rawMinutes(start, TimeRules.toMs(t(11, 7), utc)))
    }

    @Test
    fun snapDownGoesToGridThenSteps() {
        assertEquals(t(10, 0), TimeRules.snapDown(t(10, 7)))
        assertEquals(t(9, 45), TimeRules.snapDown(t(10, 0)))
    }

    @Test
    fun snapUpGoesToGridThenSteps() {
        assertEquals(t(10, 15), TimeRules.snapUp(t(10, 7)))
        assertEquals(t(10, 30), TimeRules.snapUp(t(10, 15)))
    }

    @Test
    fun endOfDayIs2359() {
        val start = TimeRules.toMs(t(14, 30), utc)
        assertEquals(TimeRules.toMs(t(23, 59), utc), TimeRules.endOfDayMs(start, utc))
    }

    @Test
    fun formatsDanishHours() {
        assertEquals("1,75", TimeRules.formatHours(105))
        assertEquals("1:45", TimeRules.formatDuration(105))
    }
}
