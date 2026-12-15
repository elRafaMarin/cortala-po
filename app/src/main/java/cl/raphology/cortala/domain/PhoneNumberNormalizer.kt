package cl.raphology.cortala.domain

/**
 * Representación normalizada de un número telefónico bajo el esquema de numeración de Chile.
 */
data class NormalizedPhone(
    val originalCleaned: String,
    val withoutCountryCode: String
)

/**
 * Utilidades de limpieza y normalización de números telefónicos para formato Chile (+56 / 56).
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
     * Limpia el número y genera su versión normalizada sin el código de país chileno (+56 o 56).
     */
    fun normalizeChile(raw: String): NormalizedPhone {
        val cleaned = clean(raw)
        val withoutCountryCode = when {
            cleaned.startsWith("+56") -> cleaned.removePrefix("+56")
            cleaned.startsWith("56") && cleaned.length > 2 -> cleaned.removePrefix("56")
            else -> cleaned
        }
        return NormalizedPhone(
            originalCleaned = cleaned,
            withoutCountryCode = withoutCountryCode
        )
    }

    /**
     * Evalúa si el número entrante (original limpio o normalizado sin +56/56) coincide con
     * el prefijo o número completo configurado en una regla.
     */
    fun matchesRule(incoming: NormalizedPhone, rulePrefixOrNumber: String): Boolean {
        val cleanRule = clean(rulePrefixOrNumber)
        if (cleanRule.isEmpty()) return false

        if (incoming.originalCleaned.startsWith(cleanRule)) return true
        if (incoming.withoutCountryCode.startsWith(cleanRule)) return true

        // Si la regla incluye explícitamente +56 (ej. "+56 9 1234 5678"), también comparamos
        // contra la versión local por si el operador entrega el número sin código de país.
        if (cleanRule.startsWith("+56") && cleanRule.length > 3) {
            val localRule = cleanRule.removePrefix("+56")
            if (incoming.withoutCountryCode.startsWith(localRule)) return true
        }

        // Si la regla es un número largo que inicia con 56 (ej. "56912345678"), extraemos el
        // número local sin afectar prefijos cortos que pudieran empezar con 56.
        if (cleanRule.startsWith("56") && cleanRule.length >= 10) {
            val localRule = cleanRule.removePrefix("56")
            if (incoming.withoutCountryCode.startsWith(localRule)) return true
        }

        return false
    }

    /**
     * Valida y limpia una entrada individual para guardarla como regla.
     * Retorna null si la entrada está vacía o no contiene dígitos válidos.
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
