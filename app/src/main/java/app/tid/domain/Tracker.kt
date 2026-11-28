package app.tid.domain

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import app.tid.data.Customer
import app.tid.data.Entry
import app.tid.data.Settings
import app.tid.data.TidDao
import app.tid.notify.MidnightReceiver
import app.tid.notify.RunningNotification
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** All state-changing operations on time entries. */
class Tracker(
    private val context: Context,
    private val dao: TidDao,
    private val settings: Settings,
) {
    private val mutex = Mutex()

    /**
     * Starts a task. If a task is running it is stopped first at [stopRunningAtMs] (or now).
     *
     * No-overbilling rule: if the last entry for the same customer is still "paid for" at the
     * requested start (its rounded end is later), the start is moved to that rounded end.
     */
    suspend fun start(
        customerName: String,
        description: String,
        startMs: Long,
        stopRunningAtMs: Long? = null,
    ) = mutex.withLock {
        autoStopLocked()
        dao.running()?.let { stopLocked(it, stopRunningAtMs ?: System.currentTimeMillis(), it.description) }

        val customer = findOrCreateCustomer(customerName)
        var start = TimeRules.truncate(startMs)
        dao.lastFinishedFor(customer.id)?.let { prev ->
            val coveredUntil = TimeRules.billedEndMs(prev.startMs, prev.endMs!!, prev.granularity)
            if (start >= prev.startMs && start < coveredUntil) start = coveredUntil
        }
        dao.insertEntry(
            Entry(
                customerId = customer.id,
                description = description.trim(),
                startMs = start,
                granularity = settings.granularity.value,
            )
        )
        dao.touchCustomer(customer.id, System.currentTimeMillis())
        RunningNotification.show(context, customer.name, start)
        MidnightReceiver.schedule(context)
    }

    /** Stops the running task. [description] null keeps the current one. Returns false if discarded (< 1 min). */
    suspend fun stop(endMs: Long, description: String? = null): Boolean = mutex.withLock {
        val running = dao.running() ?: return@withLock false
        stopLocked(running, endMs, description ?: running.description)
    }

    /** Called on app resume and from the midnight alarm. */
    suspend fun onAppResumed() = mutex.withLock {
        autoStopLocked()
        val running = dao.running()
        if (running == null) {
            RunningNotification.cancel(context)
        } else {
            RunningNotification.show(context, dao.customer(running.customerId)?.name.orEmpty(), running.startMs)
            MidnightReceiver.schedule(context)
        }
    }

    /** Saving an edit re-rounds the entry with the current granularity and clears the auto-stop flag. */
    suspend fun saveEdit(entry: Entry, customerName: String) = mutex.withLock {
        val customer = findOrCreateCustomer(customerName)
        dao.updateEntry(
            entry.copy(
                customerId = customer.id,
                description = entry.description.trim(),
                granularity = settings.granularity.value,
                autoStopped = false,
            )
        )
    }

    suspend fun acknowledgeAutoStop(entry: Entry) = mutex.withLock {
        dao.updateEntry(entry.copy(autoStopped = false))
    }

    suspend fun delete(entry: Entry) = mutex.withLock { dao.deleteEntry(entry) }

    suspend fun restore(entry: Entry) = mutex.withLock { dao.insertEntry(entry) }

    suspend fun lastDescription(customerId: Long): String = dao.lastFor(customerId)?.description.orEmpty()

    /** Returns false if the name collides with another customer. */
    suspend fun updateCustomer(customer: Customer): Boolean = mutex.withLock {
        try {
            dao.updateCustomer(customer.copy(name = customer.name.trim(), cvr = customer.cvr.trim()))
            true
        } catch (e: SQLiteConstraintException) {
            false
        }
    }

    private suspend fun findOrCreateCustomer(name: String): Customer {
        val trimmed = name.trim()
        dao.customerByName(trimmed)?.let { return it }
        val id = dao.insertCustomer(Customer(name = trimmed))
        return Customer(id = id, name = trimmed)
    }

    private suspend fun stopLocked(entry: Entry, endMs: Long, description: String, auto: Boolean = false): Boolean {
        RunningNotification.cancel(context)
        val end = minOf(TimeRules.truncate(endMs), TimeRules.endOfDayMs(entry.startMs))
        if (TimeRules.rawMinutes(entry.startMs, end) < 1) {
            dao.deleteEntry(entry)
            return false
        }
        dao.updateEntry(
            entry.copy(
                endMs = end,
                description = description.trim(),
                granularity = settings.granularity.value,
                autoStopped = auto,
            )
        )
        return true
    }

    private suspend fun autoStopLocked() {
        val running = dao.running() ?: return
        if (TimeRules.toLocal(running.startMs).toLocalDate() < LocalDate.now()) {
            stopLocked(running, TimeRules.endOfDayMs(running.startMs), running.description, auto = true)
        }
    }
}
