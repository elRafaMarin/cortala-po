package cl.raphology.cortala.data.repository

import cl.raphology.cortala.data.local.dao.BlockedCallLogDao
import cl.raphology.cortala.data.local.dao.BlockedRuleDao
import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity
import cl.raphology.cortala.data.mapper.toDomain
import cl.raphology.cortala.data.mapper.toEntity
import cl.raphology.cortala.data.preferences.UserPreferencesRepository
import cl.raphology.cortala.domain.PhoneNumberNormalizer
import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación por defecto de [CallBlockerRepository] respaldada por Room y DataStore.
 */
class DefaultCallBlockerRepository(
    private val ruleDao: BlockedRuleDao,
    private val logDao: BlockedCallLogDao,
    private val preferencesRepository: UserPreferencesRepository
) : CallBlockerRepository {

    override val allRules: Flow<List<BlockedRule>> = ruleDao.observeAllRules()
        .map { entities -> entities.map { it.toDomain() } }

    override val enabledRulesCount: Flow<Int> = ruleDao.observeEnabledRulesCount()

    override val allLogs: Flow<List<BlockedCallLog>> = logDao.observeAllLogs()
        .map { entities -> entities.map { it.toDomain() } }

    override val totalBlockedCount: Flow<Int> = logDao.observeTotalBlockedCount()

    override val blockUnknownNumbers: Flow<Boolean> = preferencesRepository.blockUnknownNumbers

    override fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int> {
        return logDao.observeBlockedCountSince(startOfDayMillis)
    }

    override suspend fun setBlockUnknownEnabled(enabled: Boolean) {
        preferencesRepository.setBlockUnknownEnabled(enabled)
    }

    override suspend fun isBlockUnknownEnabled(): Boolean {
        return preferencesRepository.isBlockUnknownEnabled()
    }

    override suspend fun getEnabledRules(): List<BlockedRule> {
        return ruleDao.getEnabledRules().map { it.toDomain() }
    }

    override suspend fun addRule(rawPrefixOrNumber: String, rawLabel: String): AddRuleResult {
        val sanitized = PhoneNumberNormalizer.sanitizeRuleInput(rawPrefixOrNumber)
            ?: return AddRuleResult.Invalid

        val existing = ruleDao.getAllPrefixesOrNumbers()
            .mapNotNull { PhoneNumberNormalizer.sanitizeRuleInput(it) }
            .toSet()

        if (sanitized in existing) {
            return AddRuleResult.Duplicate
        }

        val cleanLabel = rawLabel.trim().ifEmpty { defaultLabelFor(sanitized) }
        ruleDao.insertRule(
            BlockedRuleEntity(
                prefixOrNumber = sanitized,
                label = cleanLabel,
                isEnabled = true
            )
        )
        return AddRuleResult.Added
    }

    override suspend fun restoreRule(rule: BlockedRule) {
        ruleDao.insertRule(rule.toEntity().copy(id = 0))
    }

    override suspend fun importBulkRules(rawText: String, rawLabel: String): BulkImportResult {
        val parsed = PhoneNumberNormalizer.parseBulkInput(rawText)
        if (parsed.validEntries.isEmpty()) {
            return BulkImportResult(
                insertedCount = 0,
                duplicateCount = 0,
                invalidCount = parsed.invalidCount
            )
        }

        val existing = ruleDao.getAllPrefixesOrNumbers()
            .mapNotNull { PhoneNumberNormalizer.sanitizeRuleInput(it) }
            .toSet()

        val newEntries = parsed.validEntries.filterNot { it in existing }
        val duplicateCount = parsed.validEntries.size - newEntries.size
        val commonLabel = rawLabel.trim()

        if (newEntries.isNotEmpty()) {
            val entities = newEntries.map { entry ->
                BlockedRuleEntity(
                    prefixOrNumber = entry,
                    label = commonLabel.ifEmpty { defaultLabelFor(entry) },
                    isEnabled = true
                )
            }
            ruleDao.insertRules(entities)
        }

        return BulkImportResult(
            insertedCount = newEntries.size,
            duplicateCount = duplicateCount,
            invalidCount = parsed.invalidCount
        )
    }

    override suspend fun setRuleEnabled(ruleId: Int, isEnabled: Boolean) {
        ruleDao.updateRuleEnabled(ruleId, isEnabled)
    }

    override suspend fun deleteRule(rule: BlockedRule) {
        ruleDao.deleteRule(rule.toEntity())
    }

    override suspend fun recordBlockedCall(
        phoneNumber: String,
        reason: String,
        timestamp: Long
    ) {
        logDao.insertLog(
            BlockedCallLogEntity(
                phoneNumber = phoneNumber,
                timestamp = timestamp,
                reason = reason
            )
        )
    }

    override suspend fun clearAllLogs() {
        logDao.clearAllLogs()
    }

    private fun defaultLabelFor(sanitized: String): String {
        return when {
            sanitized.length <= 4 -> "Prefijo $sanitized"
            else -> "Número bloqueado"
        }
    }
}
