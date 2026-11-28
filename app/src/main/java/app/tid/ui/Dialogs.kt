package app.tid.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import app.tid.R
import app.tid.data.Customer
import app.tid.data.Entry
import app.tid.data.EntryRow
import app.tid.data.Settings
import app.tid.domain.TimeRules
import app.tid.export.CsvExporter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
private fun ErrorText(text: String) =
    Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

@Composable
private fun DescriptionField(value: String, onChange: (String) -> Unit) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(stringResource(R.string.description_optional)) },
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun DurationText(rawMinutes: Int, granularity: Int) {
    val text = if (rawMinutes < 1) {
        stringResource(R.string.under_one_minute)
    } else {
        stringResource(
            R.string.duration_summary,
            TimeRules.formatDuration(rawMinutes),
            hoursText(TimeRules.billedMinutes(rawMinutes, granularity)),
            granularity,
        )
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

    val error = if (runningStart != null && startAt < stopAt) stringResource(R.string.error_start_before_stop) else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.start_task)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (running != null && runningStart != null) {
                    TimeSelector(
                        label = stringResource(R.string.stop_customer_at, running.customerName),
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
                    label = stringResource(R.string.start_at),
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
            RoundIconButton(
                icon = Icons.Filled.PlayArrow,
                description = stringResource(R.string.start),
                container = TidColors.Go,
                enabled = name.isNotBlank() && error == null,
                onClick = {
                    vm.start(name, description, TimeRules.toMs(startAt), running?.let { TimeRules.toMs(stopAt) })
                    onDismiss()
                },
            )
        },
        dismissButton = { CancelButton(onDismiss) },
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
        title = { Text(stringResource(R.string.stop_customer, running.customerName)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.started_at, dayPrefix(start) + start.format(TimeRules.HM)))
                TimeSelector(stringResource(R.string.stop_at), endAt, { endAt = it }, granularity, min = start, max = TimeRules.nowMinute())
                DescriptionField(description) { description = it }
                DurationText(raw, granularity)
            }
        },
        confirmButton = {
            RoundIconButton(
                icon = DeckIcons.Stop,
                description = stringResource(R.string.stop),
                container = TidColors.Stop,
                onClick = { vm.stop(TimeRules.toMs(endAt), description); onDismiss() },
            )
        },
        dismissButton = { CancelButton(onDismiss) },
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
    val dayPattern = stringResource(R.string.day_format)
    val dateLabel = day.format(DateTimeFormatter.ofPattern(dayPattern, uiLocale())).replaceFirstChar { it.uppercase() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_entry)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(dateLabel)
                if (row.entry.autoStopped) ErrorText(stringResource(R.string.auto_stopped_warning))
                CustomerField(name, { name = it }, customers)
                DescriptionField(description) { description = it }
                TimeSelector(stringResource(R.string.start_label), startAt, { startAt = it }, granularity,
                    min = day.atStartOfDay(), max = day.atTime(23, 59), showNow = false)
                TimeSelector(stringResource(R.string.end_label), endAt, { endAt = it }, granularity,
                    min = day.atStartOfDay(), max = day.atTime(23, 59), showNow = false)
                if (raw < 1) ErrorText(stringResource(R.string.end_before_start)) else DurationText(raw, granularity)
                if (overlaps.isNotEmpty()) {
                    ErrorText(stringResource(R.string.overlaps, overlaps.joinToString { it.customerName + " " + timeRange(it.entry) }))
                }
            }
        },
        confirmButton = {
            SaveButton(
                enabled = name.isNotBlank() && raw >= 1,
                onClick = {
                    vm.save(row.entry.copy(startMs = startMs, endMs = endMs, description = description), name)
                    onDismiss()
                },
            )
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundIconButton(
                    icon = Icons.Filled.Delete,
                    description = stringResource(R.string.delete),
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    content = MaterialTheme.colorScheme.error,
                    onClick = { onDelete(row.entry); onDismiss() },
                )
                CancelButton(onDismiss)
            }
        },
    )
}

/** Shown on app start when tasks were stopped automatically at midnight. */
@Composable
fun AutoStoppedDialog(rows: List<EntryRow>, onEdit: (EntryRow) -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.stopped_at_midnight)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.stopped_at_midnight_text))
                rows.forEach { row ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${TimeRules.toLocal(row.entry.startMs).toLocalDate()}  ${row.customerName}  ${timeRange(row.entry)}",
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onEdit(row) }) { Text(stringResource(R.string.edit)) }
                    }
                }
            }
        },
        confirmButton = { SaveButton(onClick = onKeep, description = stringResource(R.string.keep_as_is)) },
    )
}

/** Cog menu: rounding and language. */
@Composable
fun SettingsDialog(granularity: Int, onSelectGranularity: (Int) -> Unit, onDismiss: () -> Unit) {
    // "" = follow phone. AppCompat stores the choice and recreates the activity.
    val currentLanguage = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
    val languages = listOf(
        "" to stringResource(R.string.language_system),
        "da" to "Dansk",
        "en" to "English",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.rounding), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.rounding_text), style = MaterialTheme.typography.bodySmall)
                Settings.GRANULARITY_OPTIONS.forEach { option ->
                    RadioRow(stringResource(R.string.minutes, option), option == granularity) { onSelectGranularity(option) }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text(stringResource(R.string.language), style = MaterialTheme.typography.titleSmall)
                languages.forEach { (tag, label) ->
                    RadioRow(label, tag == currentLanguage) {
                        if (tag != currentLanguage) {
                            AppCompatDelegate.setApplicationLocales(
                                if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { SaveButton(onClick = onDismiss, description = stringResource(R.string.close)) },
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label)
    }
}

@Composable
fun CustomersDialog(vm: MainViewModel, customers: List<Customer>, onDismiss: () -> Unit) {
    var editing by remember { mutableStateOf<Customer?>(null) }
    val locale = uiLocale()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.customers)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (customers.isEmpty()) Text(stringResource(R.string.no_customers))
                customers.sortedBy { it.name.lowercase(locale) }.forEach { c ->
                    Column(Modifier.fillMaxWidth().clickable { editing = c }.padding(vertical = 10.dp)) {
                        Text(c.name)
                        if (c.cvr.isNotBlank()) {
                            Text(stringResource(R.string.cvr_value, c.cvr), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { CancelButton(onDismiss, stringResource(R.string.close)) },
    )
    editing?.let { CustomerEditDialog(vm, it) { editing = null } }
}

@Composable
private fun CustomerEditDialog(vm: MainViewModel, customer: Customer, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(customer.name) }
    var cvr by remember { mutableStateOf(customer.cvr) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_customer)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; error = false }, label = { Text(stringResource(R.string.name)) }, singleLine = true)
                OutlinedTextField(cvr, { cvr = it.filter(Char::isDigit).take(8) }, label = { Text(stringResource(R.string.cvr)) }, singleLine = true)
                if (error) ErrorText(stringResource(R.string.duplicate_customer))
            }
        },
        confirmButton = {
            SaveButton(enabled = name.isNotBlank(), onClick = {
                scope.launch {
                    if (vm.updateCustomer(customer.copy(name = name, cvr = cvr))) onDismiss() else error = true
                }
            })
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

@Composable
fun ExportDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var months by remember { mutableStateOf<List<YearMonth>>(emptyList()) }
    LaunchedEffect(Unit) { months = vm.exportableMonths() }
    val format = DateTimeFormatter.ofPattern("MMMM yyyy", uiLocale())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_month)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                months.forEach { month ->
                    TextButton(onClick = {
                        scope.launch {
                            val title = resources.getString(R.string.export_chooser, CsvExporter.fileName(month))
                            context.startActivity(vm.exportIntent(month, title))
                            onDismiss()
                        }
                    }) { Text(month.format(format).replaceFirstChar { it.uppercase() }) }
                }
            }
        },
        confirmButton = { CancelButton(onDismiss) },
    )
}

fun timeRange(entry: Entry): String {
    val start = TimeRules.toLocal(entry.startMs).format(TimeRules.HM)
    val end = entry.endMs?.let { TimeRules.toLocal(it).format(TimeRules.HM) } ?: "…"
    return "$start–$end"
}
