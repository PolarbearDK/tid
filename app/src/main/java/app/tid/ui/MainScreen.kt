package app.tid.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tid.data.Entry
import app.tid.data.EntryRow
import app.tid.domain.TimeRules
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val running by vm.running.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val autoStopped by vm.autoStopped.collectAsStateWithLifecycle()
    val granularity by vm.granularity.collectAsStateWithLifecycle()

    var showStart by remember { mutableStateOf(false) }
    var showStop by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showCustomers by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EntryRow?>(null) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.refreshNotification()
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun deleteWithUndo(entry: Entry) {
        vm.delete(entry)
        scope.launch {
            val result = snackbar.showSnackbar("Entry deleted", "Undo", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) vm.restore(entry)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tid") },
                actions = {
                    TextButton(onClick = { showCustomers = true }) { Text("Customers") }
                    TextButton(onClick = { showExport = true }) { Text("Export") }
                    TextButton(onClick = { showSettings = true }) { Text("${granularity}m") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                RunningCard(
                    running = running,
                    granularity = granularity,
                    onStart = { showStart = true },
                    onStop = { showStop = true },
                )
            }
            entries
                .groupBy { TimeRules.toLocal(it.entry.startMs).toLocalDate() }
                .forEach { (day, rows) ->
                    item(key = "day-$day") { DayHeader(day, rows) }
                    items(rows, key = { it.entry.id }) { row -> EntryItem(row) { editing = row } }
                }
            if (entries.isEmpty()) {
                item { Text("No entries yet.", modifier = Modifier.padding(top = 24.dp)) }
            }
        }
    }

    if (showStart) StartDialog(vm, running, customers, granularity) { showStart = false }
    running?.let { if (showStop) StopDialog(vm, it, granularity) { showStop = false } }
    editing?.let { row ->
        EditEntryDialog(vm, row, entries, customers, granularity, onDismiss = { editing = null }, onDelete = ::deleteWithUndo)
    }
    if (autoStopped.isNotEmpty() && editing == null) {
        AutoStoppedDialog(autoStopped, onEdit = { editing = it }, onKeep = { vm.acknowledge(autoStopped) })
    }
    if (showSettings) SettingsDialog(granularity, vm::setGranularity) { showSettings = false }
    if (showCustomers) CustomersDialog(vm, customers) { showCustomers = false }
    if (showExport) ExportDialog(vm) { showExport = false }
}

@Composable
private fun RunningCard(running: EntryRow?, granularity: Int, onStart: () -> Unit, onStop: () -> Unit) {
    if (running == null) {
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Text("START", style = MaterialTheme.typography.titleLarge)
        }
        return
    }
    val now by rememberNowMinute()
    val start = running.entry.startMs
    val raw = TimeRules.rawMinutes(start, now).coerceAtLeast(0)
    val startText = TimeRules.toLocal(start).format(TimeRules.HM)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(running.customerName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(TimeRules.formatDuration(raw), style = MaterialTheme.typography.headlineMedium)
            }
            if (running.entry.description.isNotBlank()) Text("“${running.entry.description}”")
            Text(
                if (start > now) "Starts $startText (earlier time already billed on the previous entry)"
                else "Since $startText · ${TimeRules.formatHours(TimeRules.billedMinutes(raw, granularity))} h so far",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onStop) { Text("STOP") }
                FilledTonalButton(onClick = onStart) { Text("Switch task") }
            }
        }
    }
}

private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d. MMMM", TimeRules.DANISH)

@Composable
private fun DayHeader(day: LocalDate, rows: List<EntryRow>) {
    val total = rows.sumOf { billed(it.entry) }
    val label = when (day) {
        LocalDate.now() -> "Today"
        LocalDate.now().minusDays(1) -> "Yesterday"
        else -> day.format(DAY_FORMAT).replaceFirstChar { it.uppercase() }
    }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text("${TimeRules.formatHours(total)} h", style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun EntryItem(row: EntryRow, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)) {
        Row {
            Text(timeRange(row.entry), modifier = Modifier.padding(end = 12.dp))
            Text(row.customerName, modifier = Modifier.weight(1f))
            Text(TimeRules.formatHours(billed(row.entry)))
        }
        if (row.entry.description.isNotBlank()) {
            Text(row.entry.description, style = MaterialTheme.typography.bodySmall)
        }
        if (row.entry.autoStopped) {
            Text("⚠ auto-stopped at midnight", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun billed(entry: Entry): Int =
    TimeRules.billedMinutes(TimeRules.rawMinutes(entry.startMs, entry.endMs ?: entry.startMs), entry.granularity)
