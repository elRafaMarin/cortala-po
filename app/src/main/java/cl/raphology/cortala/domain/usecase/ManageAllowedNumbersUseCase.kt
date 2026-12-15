package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow

/**
 * Caso de uso para gestionar la Lista Blanca (números permitidos con prioridad sobre bloqueos).
 */
class ManageAllowedNumbersUseCase(
    private val repository: CallBlockerRepository
) {
    fun observeAll(): Flow<List<AllowedNumber>> = repository.allAllowedNumbers

    suspend fun add(rawPhoneNumber: String, rawLabel: String): AddRuleResult {
        return repository.addAllowedNumber(rawPhoneNumber, rawLabel)
    }

    suspend fun delete(allowedNumber: AllowedNumber) {
        repository.deleteAllowedNumber(allowedNumber)
    }

    suspend fun restore(allowedNumber: AllowedNumber) {
        repository.restoreAllowedNumber(allowedNumber)
    }
}
