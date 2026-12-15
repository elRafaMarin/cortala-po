package cl.raphology.cortala.domain.repository

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.model.ProtectionPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Contrato puro de persistencia y consulta de reglas de bloqueo, lista blanca, historial y preferencias.
 */
interface CallBlockerRepository {

    val allRules: Flow<List<BlockedRule>>
    val enabledRulesCount: Flow<Int>
    val allAllowedNumbers: Flow<List<AllowedNumber>>
    val allowedNumbersCount: Flow<Int>
    val allLogs: Flow<List<BlockedCallLog>>
    val totalBlockedCount: Flow<Int>
    val blockUnknownNumbers: Flow<Boolean>
    val protectionPreferences: Flow<ProtectionPreferences>

    fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int>

    suspend fun getProtectionPreferences(): ProtectionPreferences

    suspend fun setBlockUnknownEnabled(enabled: Boolean)

    suspend fun setAllowRepeatedCallsEnabled(enabled: Boolean)

    suspend fun setBlockInternationalCallsEnabled(enabled: Boolean)

    suspend fun setCountryCallingCode(rawCode: String)

    suspend fun updateProtectionPreferences(preferences: ProtectionPreferences)

    suspend fun isBlockUnknownEnabled(): Boolean

    suspend fun getEnabledRules(): List<BlockedRule>

    suspend fun getAllRulesSnapshot(): List<BlockedRule>

    suspend fun getAllAllowedNumbersSnapshot(): List<AllowedNumber>

    suspend fun addRule(rawPrefixOrNumber: String, rawLabel: String, isEnabled: Boolean = true): AddRuleResult

    suspend fun restoreRule(rule: BlockedRule)

    suspend fun importBulkRules(rawText: String, rawLabel: String): BulkImportResult

    suspend fun setRuleEnabled(ruleId: Int, isEnabled: Boolean)

    suspend fun deleteRule(rule: BlockedRule)

    suspend fun addAllowedNumber(rawPhoneNumber: String, rawLabel: String): AddRuleResult

    suspend fun restoreAllowedNumber(allowedNumber: AllowedNumber)

    suspend fun deleteAllowedNumber(allowedNumber: AllowedNumber)

    suspend fun hasRecentBlockedCall(phoneNumber: String, sinceMillis: Long): Boolean

    suspend fun recordBlockedCall(
        phoneNumber: String,
        reason: String,
        timestamp: Long = System.currentTimeMillis()
    )

    suspend fun clearAllLogs()
}
