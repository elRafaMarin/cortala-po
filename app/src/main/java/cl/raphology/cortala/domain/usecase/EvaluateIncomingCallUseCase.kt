package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.CallScreeningEvaluator
import cl.raphology.cortala.domain.ContactLookup
import cl.raphology.cortala.domain.ScreeningDecision
import cl.raphology.cortala.domain.repository.CallBlockerRepository

/**
 * Caso de uso que evalúa llamadas entrantes (Lista Blanca, Lista Negra, Internacional,
 * Desconocidos y Llamada Repetida) y registra las llamadas bloqueadas.
 */
class EvaluateIncomingCallUseCase(
    private val repository: CallBlockerRepository
) {
    suspend fun evaluate(
        rawIncomingNumber: String?,
        contactLookup: ContactLookup
    ): ScreeningDecision {
        val prefs = repository.getProtectionPreferences()
        val evaluator = CallScreeningEvaluator(
            getActiveRules = { repository.getEnabledRules() },
            isBlockUnknownEnabled = { prefs.blockUnknownNumbers },
            contactLookup = contactLookup,
            getAllowedNumbers = { repository.getAllAllowedNumbersSnapshot() },
            isAllowRepeatedCallsEnabled = { prefs.allowRepeatedCalls },
            isBlockInternationalEnabled = { prefs.blockInternationalCalls },
            getCountryCallingCode = { prefs.countryCallingCode },
            hasRecentBlockedCall = { phoneNumber, sinceMillis ->
                repository.hasRecentBlockedCall(phoneNumber, sinceMillis)
            }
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
