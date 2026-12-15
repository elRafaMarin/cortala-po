package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow

/**
 * Caso de uso para observar y administrar las reglas de bloqueo configuradas.
 */
class ManageRulesUseCase(
    private val repository: CallBlockerRepository
) {
    fun observeAll(): Flow<List<BlockedRule>> = repository.allRules

    suspend fun add(prefixOrNumber: String, label: String): AddRuleResult {
        return repository.addRule(prefixOrNumber, label)
    }

    suspend fun importBulk(rawText: String, label: String): BulkImportResult {
        return repository.importBulkRules(rawText, label)
    }

    suspend fun setEnabled(ruleId: Int, enabled: Boolean) {
        repository.setRuleEnabled(ruleId, enabled)
    }

    suspend fun delete(rule: BlockedRule) {
        repository.deleteRule(rule)
    }

    suspend fun restore(rule: BlockedRule) {
        repository.restoreRule(rule)
    }
}
