package cl.raphology.cortala.data.repository

import cl.raphology.cortala.data.local.dao.AllowedNumberDao
import cl.raphology.cortala.data.local.dao.BlockedCallLogDao
import cl.raphology.cortala.data.local.dao.BlockedRuleDao
import cl.raphology.cortala.data.local.entity.AllowedNumberEntity
import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity
import cl.raphology.cortala.data.mapper.toDomain
import cl.raphology.cortala.data.mapper.toEntity
import cl.raphology.cortala.data.preferences.UserPreferencesRepository
import cl.raphology.cortala.domain.PhoneNumberNormalizer
import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Implementación por defecto de [CallBlockerRepository] respaldada por Room y DataStore.
 */
class DefaultCallBlockerRepository(
    private val ruleDao: BlockedRuleDao,
    private val allowedDao: AllowedNumberDao,
    private val logDao: BlockedCallLogDao,
    private val preferencesRepository: UserPreferencesRepository
) : CallBlockerRepository {

    override val allRules: Flow<List<BlockedRule>> = ruleDao.observeAllRules()
        .map { entities -> entities.map { it.toDomain() } }

    override val enabledRulesCount: Flow<Int> = ruleDao.observeEnabledRulesCount()

    override val allAllowedNumbers: Flow<List<AllowedNumber>> = allowedDao.observeAllAllowed()
        .map { entities -> entities.map { it.toDomain() } }

    override val allowedNumbersCount: Flow<Int> = allowedDao.observeAllowedCount()

    override val allLogs: Flow<List<BlockedCallLog>> = logDao.observeAllLogs()
        .map { entities -> entities.map { it.toDomain() } }

    override val totalBlockedCount: Flow<Int> = logDao.observeTotalBlockedCount()

    override val blockUnknownNumbers: Flow<Boolean> = preferencesRepository.blockUnknownNumbers

    override val protectionPreferences: Flow<ProtectionPreferences> =
        preferencesRepository.protectionPreferences

    override fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int> {
        return logDao.observeBlockedCountSince(startOfDayMillis)
    }

    override suspend fun getProtectionPreferences(): ProtectionPreferences {
        return preferencesRepository.getProtectionPreferences()
    }

    override suspend fun setBlockUnknownEnabled(enabled: Boolean) {
        preferencesRepository.setBlockUnknownEnabled(enabled)
    }

    override suspend fun setAllowRepeatedCallsEnabled(enabled: Boolean) {
        preferencesRepository.setAllowRepeatedCallsEnabled(enabled)
    }

    override suspend fun setBlockInternationalCallsEnabled(enabled: Boolean) {
        preferencesRepository.setBlockInternationalCallsEnabled(enabled)
    }

    override suspend fun setCountryCallingCode(rawCode: String) {
        preferencesRepository.setCountryCallingCode(rawCode)
    }

    override suspend fun updateProtectionPreferences(preferences: ProtectionPreferences) {
        preferencesRepository.updateProtectionPreferences(preferences)
    }

    override suspend fun isBlockUnknownEnabled(): Boolean {
        return preferencesRepository.isBlockUnknownEnabled()
    }

    override suspend fun getEnabledRules(): List<BlockedRule> {
        return ruleDao.getEnabledRules().map { it.toDomain() }
    }

    override suspend fun getAllRulesSnapshot(): List<BlockedRule> {
        return allRules.first()
    }

    override suspend fun getAllAllowedNumbersSnapshot(): List<AllowedNumber> {
        return allowedDao.getAllAllowed().map { it.toDomain() }
    }

    override suspend fun addRule(
        rawPrefixOrNumber: String,
        rawLabel: String,
        isEnabled: Boolean
    ): AddRuleResult {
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
                isEnabled = isEnabled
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

    override suspend fun addAllowedNumber(rawPhoneNumber: String, rawLabel: String): AddRuleResult {
        val sanitized = PhoneNumberNormalizer.sanitizeRuleInput(rawPhoneNumber)
            ?: return AddRuleResult.Invalid

        val countryCode = preferencesRepository.getProtectionPreferences().countryCallingCode
        val candidateNorm = PhoneNumberNormalizer.normalize(sanitized, countryCode)

        val existing = allowedDao.getAllPhoneNumbers()
        val alreadyExists = existing.any { saved ->
            PhoneNumberNormalizer.matchesExactNumber(candidateNorm, saved, countryCode)
        }
        if (alreadyExists) {
            return AddRuleResult.Duplicate
        }

        val cleanLabel = rawLabel.trim().ifEmpty { "Número permitido" }
        allowedDao.insertAllowed(
            AllowedNumberEntity(
                phoneNumber = sanitized,
                label = cleanLabel,
                createdAt = System.currentTimeMillis()
            )
        )
        return AddRuleResult.Added
    }

    override suspend fun restoreAllowedNumber(allowedNumber: AllowedNumber) {
        allowedDao.insertAllowed(allowedNumber.toEntity().copy(id = 0))
    }

    override suspend fun deleteAllowedNumber(allowedNumber: AllowedNumber) {
        allowedDao.deleteAllowed(allowedNumber.toEntity())
    }

    override suspend fun hasRecentBlockedCall(phoneNumber: String, sinceMillis: Long): Boolean {
        return logDao.countRecentBlocksForNumber(phoneNumber, sinceMillis) > 0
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
