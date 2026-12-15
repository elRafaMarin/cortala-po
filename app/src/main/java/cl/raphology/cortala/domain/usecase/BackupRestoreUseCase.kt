package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.BackupPayload
import cl.raphology.cortala.domain.model.RestoreBackupResult
import cl.raphology.cortala.domain.repository.BackupSerializer
import cl.raphology.cortala.domain.repository.CallBlockerRepository

/**
 * Caso de uso para exportar e importar respaldos locales completos en JSON.
 */
class BackupRestoreUseCase(
    private val repository: CallBlockerRepository,
    private val serializer: BackupSerializer
) {
    suspend fun exportJson(nowMillis: Long = System.currentTimeMillis()): String {
        val payload = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = nowMillis,
            preferences = repository.getProtectionPreferences(),
            blockedRules = repository.getAllRulesSnapshot(),
            allowedNumbers = repository.getAllAllowedNumbersSnapshot()
        )
        return serializer.encode(payload)
    }

    suspend fun importJson(rawJson: String): RestoreBackupResult {
        val payload = serializer.decode(rawJson)

        var addedRules = 0
        var skippedRules = 0
        for (rule in payload.blockedRules) {
            when (repository.addRule(rule.prefixOrNumber, rule.label, rule.isEnabled)) {
                AddRuleResult.Added -> addedRules++
                AddRuleResult.Duplicate, AddRuleResult.Invalid -> skippedRules++
            }
        }

        var addedAllowed = 0
        var skippedAllowed = 0
        for (allowed in payload.allowedNumbers) {
            when (repository.addAllowedNumber(allowed.phoneNumber, allowed.label)) {
                AddRuleResult.Added -> addedAllowed++
                AddRuleResult.Duplicate, AddRuleResult.Invalid -> skippedAllowed++
            }
        }

        repository.updateProtectionPreferences(payload.preferences)

        return RestoreBackupResult(
            addedRules = addedRules,
            skippedRules = skippedRules,
            addedAllowedNumbers = addedAllowed,
            skippedAllowedNumbers = skippedAllowed,
            preferencesRestored = true
        )
    }
}
