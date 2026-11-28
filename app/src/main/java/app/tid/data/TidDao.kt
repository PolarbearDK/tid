package app.tid.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val ROW =
    "SELECT entries.*, customers.name AS customerName, customers.cvr AS customerCvr " +
        "FROM entries JOIN customers ON customers.id = entries.customerId"

@Dao
interface TidDao {
    // Customers
    @Query("SELECT * FROM customers ORDER BY lastUsed DESC, name COLLATE NOCASE")
    fun customers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun customer(id: Long): Customer?

    @Query("SELECT * FROM customers WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun customerByName(name: String): Customer?

    @Insert
    suspend fun insertCustomer(customer: Customer): Long

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Query("UPDATE customers SET lastUsed = :time WHERE id = :id")
    suspend fun touchCustomer(id: Long, time: Long)

    // Entries
    @Query("$ROW WHERE entries.endMs IS NULL LIMIT 1")
    fun runningFlow(): Flow<EntryRow?>

    @Query("SELECT * FROM entries WHERE endMs IS NULL LIMIT 1")
    suspend fun running(): Entry?

    @Query("$ROW WHERE entries.endMs IS NOT NULL AND entries.startMs >= :fromMs ORDER BY entries.startMs DESC")
    fun finishedSince(fromMs: Long): Flow<List<EntryRow>>

    @Query("$ROW WHERE entries.endMs IS NOT NULL AND entries.startMs >= :fromMs AND entries.startMs < :toMs ORDER BY entries.startMs")
    suspend fun finishedBetween(fromMs: Long, toMs: Long): List<EntryRow>

    @Query("$ROW WHERE entries.autoStopped = 1 ORDER BY entries.startMs")
    fun autoStoppedFlow(): Flow<List<EntryRow>>

    @Query("SELECT * FROM entries WHERE customerId = :customerId AND endMs IS NOT NULL ORDER BY endMs DESC LIMIT 1")
    suspend fun lastFinishedFor(customerId: Long): Entry?

    @Query("SELECT * FROM entries WHERE customerId = :customerId ORDER BY startMs DESC LIMIT 1")
    suspend fun lastFor(customerId: Long): Entry?

    @Query("SELECT MIN(startMs) FROM entries")
    suspend fun firstStart(): Long?

    @Insert
    suspend fun insertEntry(entry: Entry): Long

    @Update
    suspend fun updateEntry(entry: Entry)

    @Delete
    suspend fun deleteEntry(entry: Entry)
}
