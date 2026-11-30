package app.tid.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Pure time rules. No Android dependencies, so they are unit-testable. */
object TimeRules {
    private const val MINUTE = 60_000L

    /** Step of the ‹ / › buttons in the time selector. Only an input shortcut; times are never rounded. */
    const val STEP_MINUTES = 15
    val DANISH: Locale = Locale.forLanguageTag("da-DK")
    val HM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun toLocal(ms: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone)

    fun toMs(time: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Long =
        time.atZone(zone).toInstant().toEpochMilli()

    fun nowMinute(): LocalDateTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)

    fun truncate(ms: Long): Long = ms - Math.floorMod(ms, MINUTE)

    fun rawMinutes(startMs: Long, endMs: Long): Int = ((endMs - startMs) / MINUTE).toInt()

    /** Auto-stop time: 23:59 on the day the entry started. */
    fun endOfDayMs(startMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        toMs(toLocal(startMs, zone).toLocalDate().atTime(23, 59), zone)

    /** 10:07 -> 10:00, 10:00 -> 09:45 (step = 15). */
    fun snapDown(time: LocalDateTime, step: Int = STEP_MINUTES): LocalDateTime {
        val t = time.truncatedTo(ChronoUnit.MINUTES)
        val mod = (t.hour * 60 + t.minute) % step
        return t.minusMinutes((if (mod == 0) step else mod).toLong())
    }

    /** 10:07 -> 10:15, 10:15 -> 10:30 (step = 15). */
    fun snapUp(time: LocalDateTime, step: Int = STEP_MINUTES): LocalDateTime {
        val t = time.truncatedTo(ChronoUnit.MINUTES)
        val mod = (t.hour * 60 + t.minute) % step
        return t.plusMinutes((if (mod == 0) step else step - mod).toLong())
    }

    /** 105 -> "1,75" */
    fun formatHours(minutes: Int, locale: Locale = DANISH): String = String.format(locale, "%.2f", minutes / 60.0)

    /** 105 -> "1:45" */
    fun formatDuration(minutes: Int): String = String.format(Locale.ROOT, "%d:%02d", minutes / 60, minutes % 60)
}
