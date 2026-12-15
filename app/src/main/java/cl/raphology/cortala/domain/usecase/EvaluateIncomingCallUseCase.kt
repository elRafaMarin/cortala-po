package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.CallScreeningEvaluator
import cl.raphology.cortala.domain.ContactLookup
import cl.raphology.cortala.domain.ScreeningDecision
import cl.raphology.cortala.domain.repository.CallBlockerRepository

/**
 * Caso de uso que evalúa llamadas entrantes y registra las llamadas bloqueadas.
 */
class EvaluateIncomingCallUseCase(
    private val repository: CallBlockerRepository
) {
    suspend fun evaluate(
        rawIncomingNumber: String?,
        contactLookup: ContactLookup
    ): ScreeningDecision {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = { repository.getEnabledRules() },
            isBlockUnknownEnabled = { repository.isBlockUnknownEnabled() },
            contactLookup = contactLookup
        )
        return evaluator.evaluate(rawIncomingNumber)
    }

    suspend fun recordBlockedCall(
        phoneNumber: String,
        reason: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        repository.recordBlockedCall(
            phoneNumber = phoneNumber,
            reason = reason,
            timestamp = timestamp
        )
    }
}
