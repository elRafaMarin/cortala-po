package cl.raphology.cortala.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedCallLogDao {

    @Query("SELECT * FROM blocked_call_logs ORDER BY timestamp DESC, id DESC")
    fun observeAllLogs(): Flow<List<BlockedCallLogEntity>>

    @Query("SELECT COUNT(*) FROM blocked_call_logs")
    fun observeTotalBlockedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM blocked_call_logs WHERE timestamp >= :startOfDayMillis")
    fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM blocked_call_logs WHERE phoneNumber = :phoneNumber AND timestamp >= :sinceMillis")
    suspend fun countRecentBlocksForNumber(phoneNumber: String, sinceMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BlockedCallLogEntity)

    @Query("DELETE FROM blocked_call_logs")
    suspend fun clearAllLogs()
}
