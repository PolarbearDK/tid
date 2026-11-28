package app.tid.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import app.tid.data.EntryRow
import app.tid.domain.TimeRules
import java.io.File
import java.time.YearMonth

/**
 * One CSV per month, tuned for Danish Excel: ';' separator, decimal comma,
 * UTF-8 BOM (so æøå display correctly) and CRLF line endings.
 */
object CsvExporter {
    private val HEADER = listOf(
        "Date", "Customer", "CVR", "Description", "Start", "End",
        "Hours", "Minutes", "RawMinutes", "Granularity", "EntryId",
    )

    fun fileName(month: YearMonth) = "tid-$month.csv"

    fun write(context: Context, month: YearMonth, rows: List<EntryRow>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName(month))
        val sb = StringBuilder().append(Char(0xFEFF)) // UTF-8 BOM so Excel detects the encoding
        sb.append(HEADER.joinToString(";")).append("\r\n")
        for (row in rows) {
            val e = row.entry
            val end = e.endMs ?: continue
            val start = TimeRules.toLocal(e.startMs)
            val raw = TimeRules.rawMinutes(e.startMs, end)
            val billed = TimeRules.billedMinutes(raw, e.granularity)
            val fields = listOf(
                start.toLocalDate().toString(),
                row.customerName,
                row.customerCvr,
                e.description,
                start.format(TimeRules.HM),
                TimeRules.toLocal(end).format(TimeRules.HM),
                TimeRules.formatHours(billed),
                billed.toString(),
                raw.toString(),
                e.granularity.toString(),
                e.uuid,
            )
            sb.append(fields.joinToString(";") { escape(it) }).append("\r\n")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    fun shareIntent(context: Context, month: YearMonth, file: File, chooserTitle: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/csv")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Tid $month")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, chooserTitle)
    }

    private fun escape(value: String): String =
        if (value.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
}
