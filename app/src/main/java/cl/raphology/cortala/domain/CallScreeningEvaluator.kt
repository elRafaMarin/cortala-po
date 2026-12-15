package cl.raphology.cortala.domain

import cl.raphology.cortala.domain.model.BlockedRule

enum class ContactLookupResult {
    FOUND,
    NOT_FOUND,
    PERMISSION_MISSING_OR_ERROR
}

fun interface ContactLookup {
    fun lookup(phoneNumber: String): ContactLookupResult
}

sealed interface ScreeningDecision {
    data object Allow : ScreeningDecision
    data class Block(
        val loggedPhoneNumber: String,
        val reason: String
    ) : ScreeningDecision
}

/**
 * Motor puro de evaluación de llamadas entrantes.
 * Respeta el orden de prioridad:
 * 1) Reglas activas por prefijo/número (con normalización Chile +56/56).
 * 2) Bloqueo de números desconocidos (incluye privados/ocultos si el interruptor está activo).
 */
class CallScreeningEvaluator(
    private val getActiveRules: suspend () -> List<BlockedRule>,
    private val isBlockUnknownEnabled: suspend () -> Boolean,
    private val contactLookup: ContactLookup
) {

    suspend fun evaluate(rawIncomingNumber: String?): ScreeningDecision {
        val isUnknownRuleActive = isBlockUnknownEnabled()

        // Número privado / oculto / sin identificador
        if (rawIncomingNumber.isNullOrBlank()) {
            return if (isUnknownRuleActive) {
                ScreeningDecision.Block(
                    loggedPhoneNumber = PRIVATE_NUMBER_LABEL,
                    reason = REASON_UNKNOWN_NUMBER
                )
            } else {
                ScreeningDecision.Allow
            }
        }

        val normalized = PhoneNumberNormalizer.normalizeChile(rawIncomingNumber)
        if (normalized.originalCleaned.isEmpty()) {
            return if (isUnknownRuleActive) {
                ScreeningDecision.Block(
                    loggedPhoneNumber = PRIVATE_NUMBER_LABEL,
                    reason = REASON_UNKNOWN_NUMBER
                )
            } else {
                ScreeningDecision.Allow
            }
        }

        // Regla 1: Prefijos y números específicos en Room
        val activeRules = getActiveRules()
        val matchedRule = activeRules.firstOrNull { rule ->
            rule.isEnabled && PhoneNumberNormalizer.matchesRule(normalized, rule.prefixOrNumber)
        }
        if (matchedRule != null) {
            return ScreeningDecision.Block(
                loggedPhoneNumber = normalized.originalCleaned,
                reason = "$REASON_RULE_PREFIX${matchedRule.prefixOrNumber}"
            )
        }

        // Regla 2: Números desconocidos fuera de la agenda de contactos
        if (isUnknownRuleActive) {
            when (contactLookup.lookup(normalized.originalCleaned)) {
                ContactLookupResult.NOT_FOUND -> {
                    return ScreeningDecision.Block(
                        loggedPhoneNumber = normalized.originalCleaned,
                        reason = REASON_UNKNOWN_NUMBER
                    )
                }
                ContactLookupResult.FOUND,
                ContactLookupResult.PERMISSION_MISSING_OR_ERROR -> {
                    return ScreeningDecision.Allow
                }
            }
        }

        return ScreeningDecision.Allow
    }

    companion object {
        const val PRIVATE_NUMBER_LABEL = "Número privado / oculto"
        const val REASON_RULE_PREFIX = "Prefijo/Número bloqueado: "
        const val REASON_UNKNOWN_NUMBER = "Número no registrado en contactos"
    }
}
