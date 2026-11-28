package app.tid.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.tid.data.Customer
import app.tid.domain.TimeRules
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val DAY_MONTH = DateTimeFormatter.ofPattern("d/M")

fun dayPrefix(time: LocalDateTime): String {
    val today = LocalDate.now()
    return when (time.toLocalDate()) {
        today -> ""
        today.minusDays(1) -> "Yesterday "
        else -> time.format(DAY_MONTH) + " "
    }
}

/** Current time, updated on each whole minute. */
@Composable
fun rememberNowMinute(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(60_000 - value % 60_000 + 50)
    }
}

/**
 * Time picker: tap the time for a clock dialog, or use the step buttons.
 * ±granularity snaps to the grid (10:07 -> 10:00 -> 09:45); ±1h is a plain offset.
 */
@Composable
fun TimeSelector(
    label: String,
    value: LocalDateTime,
    onChange: (LocalDateTime) -> Unit,
    granularity: Int,
    min: LocalDateTime? = null,
    max: LocalDateTime? = null,
    showNow: Boolean = true,
) {
    val context = LocalContext.current
    fun set(t: LocalDateTime) {
        var x = t
        if (min != null && x < min) x = min
        if (max != null && x > max) x = max
        onChange(x)
    }
    val compact = PaddingValues(horizontal = 8.dp)
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                TimePickerDialog(context, { _, h, m -> set(value.withHour(h).withMinute(m)) }, value.hour, value.minute, true).show()
            }) {
                Text(dayPrefix(value) + value.format(TimeRules.HM), style = MaterialTheme.typography.headlineMedium)
            }
            if (showNow) TextButton(onClick = { set(TimeRules.nowMinute()) }) { Text("Now") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = { set(value.minusHours(1)) }, contentPadding = compact) { Text("−1h") }
            OutlinedButton(onClick = { set(TimeRules.snapDown(value, granularity)) }, contentPadding = compact) { Text("−${granularity}m") }
            OutlinedButton(onClick = { set(TimeRules.snapUp(value, granularity)) }, contentPadding = compact) { Text("+${granularity}m") }
            OutlinedButton(onClick = { set(value.plusHours(1)) }, contentPadding = compact) { Text("+1h") }
        }
    }
}

/** Free-text customer name with recent/matching customers as chips. New names are allowed. */
@Composable
fun CustomerField(value: String, onChange: (String) -> Unit, customers: List<Customer>) {
    val query = value.trim()
    val exact = customers.any { it.name.equals(query, ignoreCase = true) }
    val suggestions = customers
        .filter { query.isEmpty() || it.name.contains(query, ignoreCase = true) }
        .filterNot { it.name.equals(query, ignoreCase = true) }
        .take(8)
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text("Customer") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                suggestions.forEach { c -> SuggestionChip(onClick = { onChange(c.name) }, label = { Text(c.name) }) }
            }
        }
        if (query.isNotEmpty() && !exact) {
            Text("New customer “$query” will be created", style = MaterialTheme.typography.bodySmall)
        }
    }
}
