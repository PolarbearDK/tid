package app.tid.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.tid.data.Customer
import app.tid.data.Entry
import app.tid.data.EntryRow
import app.tid.data.Settings
import app.tid.domain.TimeRules
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun ErrorText(text: String) =
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

@Composable
private fun DescriptionField(value: String, onChange: (String) -> Unit) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text("Description (optional)") },
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun DurationText(rawMinutes: Int, granularity: Int) {
    val text = if (rawMinutes < 1) {
        "Under 1 minute – the entry will be discarded"
    } else {
        "${TimeRules.formatDuration(rawMinutes)} → ${TimeRules.formatHours(TimeRules.billedMinutes(rawMinutes, granularity))} h " +
            "(rounded up to $granularity min)"
    }
    Text(text, style = MaterialTheme.typography.bodySmall)
}

/**
 * Start a task. If one is running, the dialog first asks when to stop it.
 * The description is prefilled with the last description used for the chosen customer.
 */
@Composable
fun StartDialog(
    vm: MainViewModel,
    running: EntryRow?,
    customers: List<Customer>,
    granularity: Int,
    onDismiss: () -> Unit,
) {
    val now = remember { TimeRules.nowMinute() }
    var stopAt by remember { mutableStateOf(now) }
    var startAt by remember { mutableStateOf(now) }
    var startTouched by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var descriptionTouched by remember { mutableStateOf(false) }
    val runningStart = running?.let { TimeRules.toLocal(it.entry.startMs) }

    LaunchedEffect(name) {
        if (!descriptionTouched) {
            val match = customers.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
            description = match?.let { vm.lastDescription(it.id) }.orEmpty()
        }
    }

    val error = when {
        runningStart != null && startAt < stopAt -> "The new task can't start before the running task stops"
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start task") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (running != null && runningStart != null) {
                    TimeSelector(
                        label = "Stop ${running.customerName} at",
                        value = stopAt,
                        onChange = {
                            stopAt = it
                            if (!startTouched) startAt = it
                        },
                        granularity = granularity,
                        min = runningStart,
                        max = TimeRules.nowMinute(),
                    )
                    HorizontalDivider()
                }
                CustomerField(name, { name = it }, customers)
                DescriptionField(description) { description = it; descriptionTouched = true }
                TimeSelector(
                    label = "Start at",
                    value = startAt,
                    onChange = { startAt = it; startTouched = true },
                    granularity = granularity,
                    min = LocalDate.now().atStartOfDay(),
                    max = TimeRules.nowMinute(),
                )
                error?.let { ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && error == null,
                onClick = {
                    vm.start(name, description, TimeRules.toMs(startAt), running?.let { TimeRules.toMs(stopAt) })
                    onDismiss()
                },
            ) { Text("Start") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun StopDialog(vm: MainViewModel, running: EntryRow, granularity: Int, onDismiss: () -> Unit) {
    var endAt by remember { mutableStateOf(TimeRules.nowMinute()) }
    var description by remember { mutableStateOf(running.entry.description) }
    val start = TimeRules.toLocal(running.entry.startMs)
    val raw = TimeRules.rawMinutes(running.entry.startMs, TimeRules.toMs(endAt))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stop ${running.customerName}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Started ${dayPrefix(start)}${start.format(TimeRules.HM)}")
                TimeSelector("Stop at", endAt, { endAt = it }, granularity, min = start, max = TimeRules.nowMinute())
                DescriptionField(description) { description = it }
                DurationText(raw, granularity)
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.stop(TimeRules.toMs(endAt), description); onDismiss() }) { Text("Stop") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Edit a finished entry. Saving re-rounds it with the current granularity. */
@Composable
fun EditEntryDialog(
    vm: MainViewModel,
    row: EntryRow,
    allEntries: List<EntryRow>,
    customers: List<Customer>,
    granularity: Int,
    onDismiss: () -> Unit,
    onDelete: (Entry) -> Unit,
) {
    val day = TimeRules.toLocal(row.entry.startMs).toLocalDate()
    var name by remember { mutableStateOf(row.customerName) }
    var description by remember { mutableStateOf(row.entry.description) }
    var startAt by remember { mutableStateOf(TimeRules.toLocal(row.entry.startMs)) }
    var endAt by remember { mutableStateOf(TimeRules.toLocal(row.entry.endMs!!)) }
    val startMs = TimeRules.toMs(startAt)
    val endMs = TimeRules.toMs(endAt)
    val raw = TimeRules.rawMinutes(startMs, endMs)
    val overlaps = allEntries.filter {
        it.entry.id != row.entry.id && it.entry.startMs < endMs && (it.entry.endMs ?: Long.MAX_VALUE) > startMs
    }
    val dateLabel = day.format(DateTimeFormatter.ofPattern("EEEE d. MMMM", TimeRules.DANISH))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(dateLabel)
                if (row.entry.autoStopped) ErrorText("Auto-stopped at midnight – check the end time")
                CustomerField(name, { name = it }, customers)
                DescriptionField(description) { description = it }
                TimeSelector("Start", startAt, { startAt = it }, granularity,
                    min = day.atStartOfDay(), max = day.atTime(23, 59), showNow = false)
                TimeSelector("End", endAt, { endAt = it }, granularity,
                    min = day.atStartOfDay(), max = day.atTime(23, 59), showNow = false)
                if (raw < 1) ErrorText("End must be after start") else DurationText(raw, granularity)
                if (overlaps.isNotEmpty()) {
                    ErrorText("Overlaps with " + overlaps.joinToString { it.customerName + " " + timeRange(it.entry) })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && raw >= 1,
                onClick = {
                    vm.save(row.entry.copy(startMs = startMs, endMs = endMs, description = description), name)
                    onDismiss()
                },
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onDelete(row.entry); onDismiss() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** Shown on app start when tasks were stopped automatically at midnight. */
@Composable
fun AutoStoppedDialog(rows: List<EntryRow>, onEdit: (EntryRow) -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Stopped at midnight") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("These tasks were still running at midnight and were stopped at 23:59. Did you forget to stop them?")
                rows.forEach { row ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${TimeRules.toLocal(row.entry.startMs).toLocalDate()}  ${row.customerName}  ${timeRange(row.entry)}",
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onEdit(row) }) { Text("Edit") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onKeep) { Text("Keep as is") } },
    )
}

@Composable
fun SettingsDialog(granularity: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rounding") },
        text = {
            Column {
                Text(
                    "Each entry is rounded up to this many minutes. Changing it does not affect existing entries until you edit them.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Settings.GRANULARITY_OPTIONS.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().selectable(option == granularity) { onSelect(option) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == granularity, onClick = { onSelect(option) })
                        Text("$option min")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun CustomersDialog(vm: MainViewModel, customers: List<Customer>, onDismiss: () -> Unit) {
    var editing by remember { mutableStateOf<Customer?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customers") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (customers.isEmpty()) Text("No customers yet. They are created when you start a task.")
                customers.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { c ->
                    Column(Modifier.fillMaxWidth().clickable { editing = c }.padding(vertical = 10.dp)) {
                        Text(c.name)
                        if (c.cvr.isNotBlank()) Text("CVR ${c.cvr}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
    editing?.let { CustomerEditDialog(vm, it) { editing = null } }
}

@Composable
private fun CustomerEditDialog(vm: MainViewModel, customer: Customer, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(customer.name) }
    var cvr by remember { mutableStateOf(customer.cvr) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; error = null }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(cvr, { cvr = it.filter(Char::isDigit).take(8) }, label = { Text("CVR") }, singleLine = true)
                error?.let { ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                scope.launch {
                    if (vm.updateCustomer(customer.copy(name = name, cvr = cvr))) onDismiss()
                    else error = "Another customer already has that name"
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ExportDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var months by remember { mutableStateOf<List<YearMonth>>(emptyList()) }
    LaunchedEffect(Unit) { months = vm.exportableMonths() }
    val format = DateTimeFormatter.ofPattern("MMMM yyyy", TimeRules.DANISH)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export month as CSV") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                months.forEach { month ->
                    TextButton(onClick = {
                        scope.launch {
                            context.startActivity(vm.exportIntent(month))
                            onDismiss()
                        }
                    }) { Text(month.format(format)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

fun timeRange(entry: Entry): String {
    val start = TimeRules.toLocal(entry.startMs).format(TimeRules.HM)
    val end = entry.endMs?.let { TimeRules.toLocal(it).format(TimeRules.HM) } ?: "…"
    return "$start–$end"
}
