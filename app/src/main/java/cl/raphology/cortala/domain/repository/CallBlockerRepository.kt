package cl.raphology.cortala.domain.repository

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrato puro de persistencia y consulta de reglas de bloqueo, historial y preferencias.
 */
interface CallBlockerRepository {

    val allRules: Flow<List<BlockedRule>>
    val enabledRulesCount: Flow<Int>
    val allLogs: Flow<List<BlockedCallLog>>
    val totalBlockedCount: Flow<Int>
    val blockUnknownNumbers: Flow<Boolean>

    fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int>

    suspend fun setBlockUnknownEnabled(enabled: Boolean)

    suspend fun isBlockUnknownEnabled(): Boolean

    suspend fun getEnabledRules(): List<BlockedRule>

    suspend fun addRule(rawPrefixOrNumber: String, rawLabel: String): AddRuleResult

    suspend fun restoreRule(rule: BlockedRule)

    suspend fun importBulkRules(rawText: String, rawLabel: String): BulkImportResult

    suspend fun setRuleEnabled(ruleId: Int, isEnabled: Boolean)

    suspend fun deleteRule(rule: BlockedRule)

    suspend fun recordBlockedCall(
        phoneNumber: String,
        reason: String,
        timestamp: Long = System.currentTimeMillis()
    )

    suspend fun clearAllLogs()
}
