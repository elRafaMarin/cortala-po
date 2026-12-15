package cl.raphology.cortala.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedRuleDao {

    @Query("SELECT * FROM blocked_rules ORDER BY id DESC")
    fun observeAllRules(): Flow<List<BlockedRuleEntity>>

    @Query("SELECT COUNT(*) FROM blocked_rules WHERE isEnabled = 1")
    fun observeEnabledRulesCount(): Flow<Int>

    @Query("SELECT * FROM blocked_rules WHERE isEnabled = 1 ORDER BY id ASC")
    suspend fun getEnabledRules(): List<BlockedRuleEntity>

    @Query("SELECT prefixOrNumber FROM blocked_rules")
    suspend fun getAllPrefixesOrNumbers(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: BlockedRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<BlockedRuleEntity>)

    @Query("UPDATE blocked_rules SET isEnabled = :isEnabled WHERE id = :ruleId")
    suspend fun updateRuleEnabled(ruleId: Int, isEnabled: Boolean)

    @Delete
    suspend fun deleteRule(rule: BlockedRuleEntity)
}
