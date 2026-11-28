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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tid.R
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

    // rememberSaveable: dialogs survive the activity restart caused by a language change or rotation.
    var showStart by rememberSaveable { mutableStateOf(false) }
    var showStop by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCustomers by rememberSaveable { mutableStateOf(false) }
    var showExport by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EntryRow?>(null) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedText = stringResource(R.string.entry_deleted)
    val undoText = stringResource(R.string.undo)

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
            val result = snackbar.showSnackbar(deletedText, undoText, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) vm.restore(entry)
        }
    }

    // A running task can be stopped from the notification while the stop page is open.
    LaunchedEffect(running == null) { if (running == null) showStop = false }

    // Pages replace the main screen; ← or the back gesture returns here.
    val current = running
    when {
        editing != null -> {
            val row = editing!!
            EditEntryPage(vm, row, entries, customers, granularity, onDismiss = { editing = null }, onDelete = ::deleteWithUndo)
            return
        }
        showStart -> { StartPage(vm, current, customers, granularity) { showStart = false }; return }
        showStop && current != null -> { StopPage(vm, current, granularity) { showStop = false }; return }
        showSettings -> { SettingsPage(granularity, vm::setGranularity) { showSettings = false }; return }
        showCustomers -> { CustomersPage(vm, customers) { showCustomers = false }; return }
        showExport -> { ExportPage(vm) { showExport = false }; return }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = { showCustomers = true }) {
                        Icon(Icons.Filled.Person, contentDescription = stringResource(R.string.customers))
                    }
                    IconButton(onClick = { showExport = true }) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.export))
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        ) {
            item {
                if (current == null) {
                    IdleDeck(onStart = { showStart = true })
                } else {
                    RunningCard(current, granularity, onStop = { showStop = true }, onSwitch = { showStart = true })
                }
            }
            entries
                .groupBy { TimeRules.toLocal(it.entry.startMs).toLocalDate() }
                .forEach { (day, rows) ->
                    item(key = "day-$day") { DayHeader(day, rows) }
                    items(rows, key = { it.entry.id }) { row -> EntryItem(row) { editing = row } }
                }
            if (entries.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.no_entries),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    )
                }
            }
        }
    }

    if (autoStopped.isNotEmpty()) {
        AutoStoppedDialog(autoStopped, onEdit = { editing = it }, onKeep = { vm.acknowledge(autoStopped) })
    }
}

/** Nothing running: one big green play button. */
@Composable
private fun IdleDeck(onStart: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RoundIconButton(
            icon = Icons.Filled.PlayArrow,
            description = stringResource(R.string.start_task),
            onClick = onStart,
            container = TidColors.Go,
            size = 128.dp,
        )
        Text(stringResource(R.string.start_task), style = MaterialTheme.typography.titleMedium)
    }
}

/** Something running: customer, elapsed time, big red stop and a smaller "switch task". */
@Composable
private fun RunningCard(running: EntryRow, granularity: Int, onStop: () -> Unit, onSwitch: () -> Unit) {
    val now by rememberNowMinute()
    val start = running.entry.startMs
    val raw = TimeRules.rawMinutes(start, now).coerceAtLeast(0)
    val startText = TimeRules.toLocal(start).format(TimeRules.HM)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(running.customerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (running.entry.description.isNotBlank()) {
                        Text(running.entry.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(TimeRules.formatDuration(raw), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Light)
            }
            Text(
                if (start > now) stringResource(R.string.starts_later, startText)
                else stringResource(R.string.since_so_far, startText, hoursText(TimeRules.billedMinutes(raw, granularity))),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(
                    icon = DeckIcons.Stop,
                    description = stringResource(R.string.stop),
                    onClick = onStop,
                    container = TidColors.Stop,
                    size = 88.dp,
                )
                RoundIconButton(
                    icon = DeckIcons.SkipNext,
                    description = stringResource(R.string.switch_task),
                    onClick = onSwitch,
                    container = TidColors.Switch,
                    size = 88.dp,
                )
            }
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate, rows: List<EntryRow>) {
    val total = rows.sumOf { billed(it.entry) }
    val pattern = stringResource(R.string.day_format)
    val locale = uiLocale()
    val label = when (day) {
        LocalDate.now() -> stringResource(R.string.today)
        LocalDate.now().minusDays(1) -> stringResource(R.string.yesterday)
        else -> day.format(DateTimeFormatter.ofPattern(pattern, locale)).replaceFirstChar { it.uppercase() }
    }
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Row(Modifier.padding(bottom = 6.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(hoursText(total), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun EntryItem(row: EntryRow, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp)) {
        Row {
            Text(
                timeRange(row.entry),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(row.customerName, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(TimeRules.formatHours(billed(row.entry), uiLocale()))
        }
        if (row.entry.description.isNotBlank()) {
            Text(
                row.entry.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (row.entry.autoStopped) {
            Text(
                stringResource(R.string.auto_stopped_mark),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun billed(entry: Entry): Int =
    TimeRules.billedMinutes(TimeRules.rawMinutes(entry.startMs, entry.endMs ?: entry.startMs), entry.granularity)
