package cl.raphology.cortala.domain

import cl.raphology.cortala.domain.model.ProtectionPreferences

/**
 * Representación normalizada de un número telefónico respecto al código de país configurado.
 */
data class NormalizedPhone(
    val originalCleaned: String,
    val withoutCountryCode: String
)

/**
 * Utilidades de limpieza, normalización y evaluación de números telefónicos.
 * Por defecto opera con el código de país de Chile (+56 / 56), configurable para otros países.
 */
object PhoneNumberNormalizer {

    private val SEPARATORS_REGEX = Regex("[\\s\\-().]+")
    private val VALID_RULE_PATTERN = Regex("^\\+?[0-9]+$")
    private val BULK_SPLIT_REGEX = Regex("[,;\\r\\n]+")

    /**
     * Elimina espacios, guiones, paréntesis y puntos manteniendo el prefijo '+' inicial si existe.
     */
    fun clean(raw: String): String {
        return raw.trim().replace(SEPARATORS_REGEX, "")
    }

    /**
     * Normaliza un código de país a formato "+XX" (ej. "56" -> "+56").
     */
    fun normalizeCountryCode(rawCode: String): String {
        val digits = rawCode.filter { it.isDigit() }
        return if (digits.isEmpty()) ProtectionPreferences.DEFAULT_COUNTRY_CODE else "+$digits"
    }

    /**
     * Limpia el número y genera su versión normalizada sin el código de país configurado.
     */
    fun normalize(
        raw: String,
        countryCallingCode: String = ProtectionPreferences.DEFAULT_COUNTRY_CODE
    ): NormalizedPhone {
        val cleaned = clean(raw)
        val codeWithPlus = normalizeCountryCode(countryCallingCode)
        val codeDigits = codeWithPlus.removePrefix("+")
        val internationalDoubleZero = "00$codeDigits"

        val withoutCountryCode = when {
            cleaned.startsWith(codeWithPlus) && cleaned.length > codeWithPlus.length ->
                cleaned.removePrefix(codeWithPlus)
            cleaned.startsWith(internationalDoubleZero) && cleaned.length > internationalDoubleZero.length ->
                cleaned.removePrefix(internationalDoubleZero)
            cleaned.startsWith(codeDigits) && cleaned.length > codeDigits.length ->
                cleaned.removePrefix(codeDigits)
            else -> cleaned
        }
        return NormalizedPhone(
            originalCleaned = cleaned,
            withoutCountryCode = withoutCountryCode
        )
    }

    /**
     * Alias de compatibilidad para normalización con formato Chile (+56 / 56).
     */
    fun normalizeChile(raw: String): NormalizedPhone {
        return normalize(raw, ProtectionPreferences.DEFAULT_COUNTRY_CODE)
    }

    /**
     * Determina si un número entrante corresponde a una llamada internacional (prefijo '+' o '00'
     * distinto al código de país configurado por el usuario).
     */
    fun isInternationalNumber(
        incoming: NormalizedPhone,
        countryCallingCode: String = ProtectionPreferences.DEFAULT_COUNTRY_CODE
    ): Boolean {
        val cleaned = incoming.originalCleaned
        if (cleaned.isEmpty()) return false
        val codeWithPlus = normalizeCountryCode(countryCallingCode)
        val codeDigits = codeWithPlus.removePrefix("+")

        return when {
            cleaned.startsWith("+") -> !cleaned.startsWith(codeWithPlus)
            cleaned.startsWith("00") && cleaned.length > 4 -> !cleaned.startsWith("00$codeDigits")
            else -> false
        }
    }

    /**
     * Evalúa si el número entrante (original limpio o normalizado sin código de país) coincide con
     * el prefijo o número completo configurado en una regla de Lista Negra.
     */
    fun matchesRule(
        incoming: NormalizedPhone,
        rulePrefixOrNumber: String,
        countryCallingCode: String = ProtectionPreferences.DEFAULT_COUNTRY_CODE
    ): Boolean {
        val cleanRule = clean(rulePrefixOrNumber)
        if (cleanRule.isEmpty()) return false

        if (incoming.originalCleaned.startsWith(cleanRule)) return true
        if (incoming.withoutCountryCode.startsWith(cleanRule)) return true

        val codeWithPlus = normalizeCountryCode(countryCallingCode)
        val codeDigits = codeWithPlus.removePrefix("+")

        // Si la regla incluye explícitamente el código de país (ej. "+56 9 1234 5678"),
        // también comparamos contra la versión local por si el operador omite el código.
        if (cleanRule.startsWith(codeWithPlus) && cleanRule.length > codeWithPlus.length) {
            val localRule = cleanRule.removePrefix(codeWithPlus)
            if (incoming.withoutCountryCode.startsWith(localRule)) return true
        }

        // Si la regla es un número largo que inicia con los dígitos del país (ej. "56912345678"),
        // extraemos la parte local sin afectar prefijos cortos que empiecen con esos dígitos.
        if (cleanRule.startsWith(codeDigits) && cleanRule.length >= codeDigits.length + 8) {
            val localRule = cleanRule.removePrefix(codeDigits)
            if (incoming.withoutCountryCode.startsWith(localRule)) return true
        }

        return false
    }

    /**
     * Evalúa coincidencia exacta de un número contra una entrada de Lista Blanca (Excepciones),
     * tolerando diferencias de formato (+56 vs local).
     */
    fun matchesExactNumber(
        incoming: NormalizedPhone,
        allowedNumber: String,
        countryCallingCode: String = ProtectionPreferences.DEFAULT_COUNTRY_CODE
    ): Boolean {
        val allowedNormalized = normalize(allowedNumber, countryCallingCode)
        if (allowedNormalized.originalCleaned.isEmpty()) return false

        return incoming.originalCleaned == allowedNormalized.originalCleaned ||
            (incoming.withoutCountryCode.isNotEmpty() &&
                incoming.withoutCountryCode == allowedNormalized.withoutCountryCode)
    }

    /**
     * Valida y limpia una entrada individual para guardarla como regla o número permitido.
     */
    fun sanitizeRuleInput(raw: String): String? {
        val cleaned = clean(raw)
        if (cleaned.isEmpty()) return null
        if (!VALID_RULE_PATTERN.matches(cleaned)) return null
        if (cleaned.none { it.isDigit() }) return null
        return cleaned
    }

    /**
     * Extrae candidatos limpios desde texto pegado separado por comas, puntos y coma o saltos de línea.
     */
    fun parseBulkInput(rawText: String): BulkParseResult {
        if (rawText.isBlank()) return BulkParseResult(emptyList(), 0)
        val tokens = rawText.split(BULK_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val validItems = LinkedHashSet<String>()
        var invalidCount = 0

        for (token in tokens) {
            val sanitized = sanitizeRuleInput(token)
            if (sanitized != null) {
                validItems.add(sanitized)
            } else {
                invalidCount++
            }
        }

        return BulkParseResult(
            validEntries = validItems.toList(),
            invalidCount = invalidCount
        )
    }

    data class BulkParseResult(
        val validEntries: List<String>,
        val invalidCount: Int
    )
}
