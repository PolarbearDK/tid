package app.tid.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "customers", indices = [Index(value = ["name"], unique = true)])
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val cvr: String = "",
    /** Epoch millis of last start; used to sort autocomplete. */
    val lastUsed: Long = 0,
)

/**
 * One block of work. Times are epoch millis truncated to whole minutes.
 * [endMs] == null means the entry is running.
 * [granularity] is the rounding (minutes) frozen when the entry was stopped or last edited.
 */
@Entity(tableName = "entries", indices = [Index("customerId"), Index("startMs")])
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val customerId: Long,
    val description: String = "",
    val startMs: Long,
    val endMs: Long? = null,
    val granularity: Int,
    /** Stopped automatically at 23:59 and not yet reviewed by the user. */
    val autoStopped: Boolean = false,
)

data class EntryRow(
    @Embedded val entry: Entry,
    val customerName: String,
    val customerCvr: String,
)
