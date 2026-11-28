package app.tid.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Pure time/rounding rules. No Android dependencies, so they are unit-testable. */
object TimeRules {
    private const val MINUTE = 60_000L
    val DANISH: Locale = Locale.forLanguageTag("da-DK")
    val HM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun toLocal(ms: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), zone)

    fun toMs(time: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Long =
        time.atZone(zone).toInstant().toEpochMilli()

    fun nowMinute(): LocalDateTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)

    fun truncate(ms: Long): Long = ms - Math.floorMod(ms, MINUTE)

    fun rawMinutes(startMs: Long, endMs: Long): Int = ((endMs - startMs) / MINUTE).toInt()

    /** Ceiling to granularity: 1..15 -> 15, 16..30 -> 30 (g = 15). Under 1 minute -> 0. */
    fun billedMinutes(rawMinutes: Int, granularity: Int): Int =
        if (rawMinutes < 1) 0 else ((rawMinutes + granularity - 1) / granularity) * granularity

    /** The end time the customer is effectively billed until. */
    fun billedEndMs(startMs: Long, endMs: Long, granularity: Int): Long =
        startMs + billedMinutes(rawMinutes(startMs, endMs), granularity) * MINUTE

    /** Auto-stop time: 23:59 on the day the entry started. */
    fun endOfDayMs(startMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        toMs(toLocal(startMs, zone).toLocalDate().atTime(23, 59), zone)

    /** 10:07 -> 10:00, 10:00 -> 09:45 (g = 15). */
    fun snapDown(time: LocalDateTime, granularity: Int): LocalDateTime {
        val t = time.truncatedTo(ChronoUnit.MINUTES)
        val mod = (t.hour * 60 + t.minute) % granularity
        return t.minusMinutes((if (mod == 0) granularity else mod).toLong())
    }

    /** 10:07 -> 10:15, 10:15 -> 10:30 (g = 15). */
    fun snapUp(time: LocalDateTime, granularity: Int): LocalDateTime {
        val t = time.truncatedTo(ChronoUnit.MINUTES)
        val mod = (t.hour * 60 + t.minute) % granularity
        return t.plusMinutes((if (mod == 0) granularity else granularity - mod).toLong())
    }

    /** 105 -> "1,75" */
    fun formatHours(minutes: Int, locale: Locale = DANISH): String = String.format(locale, "%.2f", minutes / 60.0)

    /** 105 -> "1:45" */
    fun formatDuration(minutes: Int): String = String.format(Locale.ROOT, "%d:%02d", minutes / 60, minutes % 60)
}
