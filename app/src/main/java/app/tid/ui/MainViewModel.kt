package app.tid.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.tid.TidApp
import app.tid.data.Customer
import app.tid.data.Entry
import app.tid.data.EntryRow
import app.tid.domain.TimeRules
import app.tid.export.CsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val tid = app as TidApp
    private val dao = tid.db.dao()
    private val tracker = tid.tracker

    val granularity: StateFlow<Int> = tid.settings.granularity
    val customers = dao.customers().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val running = dao.runningFlow().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val entries = dao.finishedSince(TimeRules.toMs(LocalDate.now().minusDays(62).atStartOfDay()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val autoStopped = dao.autoStoppedFlow().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun start(customerName: String, description: String, startMs: Long, stopRunningAtMs: Long?) =
        viewModelScope.launch { tracker.start(customerName, description, startMs, stopRunningAtMs) }

    fun stop(endMs: Long, description: String) = viewModelScope.launch { tracker.stop(endMs, description) }

    fun save(entry: Entry, customerName: String) = viewModelScope.launch { tracker.saveEdit(entry, customerName) }

    fun delete(entry: Entry) = viewModelScope.launch { tracker.delete(entry) }

    fun restore(entry: Entry) = viewModelScope.launch { tracker.restore(entry) }

    fun acknowledge(rows: List<EntryRow>) = viewModelScope.launch {
        rows.forEach { tracker.acknowledgeAutoStop(it.entry) }
    }

    fun refreshNotification() = viewModelScope.launch { tracker.onAppResumed() }

    fun setGranularity(minutes: Int) = tid.settings.setGranularity(minutes)

    suspend fun lastDescription(customerId: Long): String = tracker.lastDescription(customerId)

    suspend fun updateCustomer(customer: Customer): Boolean = tracker.updateCustomer(customer)

    /** Months from the first entry until now, newest first. */
    suspend fun exportableMonths(): List<YearMonth> {
        val now = YearMonth.now()
        val first = dao.firstStart()?.let { YearMonth.from(TimeRules.toLocal(it)) } ?: now
        return generateSequence(now) { it.minusMonths(1) }.takeWhile { it >= first }.toList()
    }

    suspend fun exportIntent(month: YearMonth, chooserTitle: String): Intent {
        val from = TimeRules.toMs(month.atDay(1).atStartOfDay())
        val to = TimeRules.toMs(month.plusMonths(1).atDay(1).atStartOfDay())
        val rows = dao.finishedBetween(from, to)
        val file = withContext(Dispatchers.IO) { CsvExporter.write(tid, month, rows) }
        return CsvExporter.shareIntent(tid, month, file, chooserTitle)
    }
}
