package cl.raphology.cortala.domain

import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.ProtectionPreferences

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
 * Orden estricto de prioridad:
 * 0) Lista Blanca / Excepciones (siempre permite).
 * 1) Reglas activas de Lista Negra por prefijo/número (normalización por país).
 * 2) Bloqueo de llamadas internacionales (si está activo y el número no está en contactos).
 * 3) Bloqueo de números desconocidos/privados (con excepción opcional de llamada repetida en 3 min).
 */
class CallScreeningEvaluator(
    private val getActiveRules: suspend () -> List<BlockedRule>,
    private val isBlockUnknownEnabled: suspend () -> Boolean,
    private val contactLookup: ContactLookup,
    private val getAllowedNumbers: suspend () -> List<AllowedNumber> = { emptyList() },
    private val isAllowRepeatedCallsEnabled: suspend () -> Boolean = { false },
    private val isBlockInternationalEnabled: suspend () -> Boolean = { false },
    private val getCountryCallingCode: suspend () -> String = { ProtectionPreferences.DEFAULT_COUNTRY_CODE },
    private val hasRecentBlockedCall: suspend (phoneNumber: String, sinceMillis: Long) -> Boolean = { _, _ -> false },
    private val currentTimeMillis: () -> Long = { System.currentTimeMillis() }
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

        val countryCode = getCountryCallingCode()
        val normalized = PhoneNumberNormalizer.normalize(rawIncomingNumber, countryCode)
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

        // Regla 0: Lista Blanca / Excepciones (prioridad máxima)
        val allowedNumbers = getAllowedNumbers()
        val isExplicitlyAllowed = allowedNumbers.any { allowed ->
            PhoneNumberNormalizer.matchesExactNumber(normalized, allowed.phoneNumber, countryCode)
        }
        if (isExplicitlyAllowed) {
            return ScreeningDecision.Allow
        }

        // Regla 1: Prefijos y números específicos en Lista Negra
        val activeRules = getActiveRules()
        val matchedRule = activeRules.firstOrNull { rule ->
            rule.isEnabled && PhoneNumberNormalizer.matchesRule(normalized, rule.prefixOrNumber, countryCode)
        }
        if (matchedRule != null) {
            return ScreeningDecision.Block(
                loggedPhoneNumber = normalized.originalCleaned,
                reason = "$REASON_RULE_PREFIX${matchedRule.prefixOrNumber}"
            )
        }

        // Consulta lazy a contactos para Regla 2 y Regla 3 (una sola consulta como máximo)
        var cachedContactResult: ContactLookupResult? = null
        fun lookupContact(): ContactLookupResult {
            return cachedContactResult ?: contactLookup.lookup(normalized.originalCleaned).also {
                cachedContactResult = it
            }
        }

        // Regla 2: Llamadas internacionales fuera de contactos
        if (isBlockInternationalEnabled() && PhoneNumberNormalizer.isInternationalNumber(normalized, countryCode)) {
            when (lookupContact()) {
                ContactLookupResult.NOT_FOUND -> {
                    return ScreeningDecision.Block(
                        loggedPhoneNumber = normalized.originalCleaned,
                        reason = REASON_INTERNATIONAL_CALL
                    )
                }
                ContactLookupResult.FOUND,
                ContactLookupResult.PERMISSION_MISSING_OR_ERROR -> Unit
            }
        }

        // Regla 3: Números desconocidos fuera de la agenda de contactos
        if (isUnknownRuleActive) {
            when (lookupContact()) {
                ContactLookupResult.NOT_FOUND -> {
                    if (isAllowRepeatedCallsEnabled()) {
                        val windowStart = currentTimeMillis() - REPEATED_CALL_WINDOW_MS
                        if (hasRecentBlockedCall(normalized.originalCleaned, windowStart)) {
                            return ScreeningDecision.Allow
                        }
                    }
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
        const val REASON_INTERNATIONAL_CALL = "Llamada internacional bloqueada"
        const val REASON_UNKNOWN_NUMBER = "Número no registrado en contactos"
        const val REPEATED_CALL_WINDOW_MS = 3 * 60 * 1_000L
    }
}
