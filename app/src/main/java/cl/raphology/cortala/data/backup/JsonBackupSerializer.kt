package cl.raphology.cortala.data.backup

import cl.raphology.cortala.domain.PhoneNumberNormalizer
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BackupPayload
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.repository.BackupSerializer

/**
 * Serializador JSON puro en Kotlin (sin dependencias externas ni stubs de android.jar),
 * 100% compatible con Android y pruebas unitarias JVM.
 */
class JsonBackupSerializer : BackupSerializer {

    override fun encode(payload: BackupPayload): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"schemaVersion\": ").append(payload.schemaVersion).append(",\n")
        sb.append("  \"exportedAtMillis\": ").append(payload.exportedAtMillis).append(",\n")
        sb.append("  \"preferences\": {\n")
        sb.append("    \"blockUnknownNumbers\": ").append(payload.preferences.blockUnknownNumbers).append(",\n")
        sb.append("    \"allowRepeatedCalls\": ").append(payload.preferences.allowRepeatedCalls).append(",\n")
        sb.append("    \"blockInternationalCalls\": ").append(payload.preferences.blockInternationalCalls).append(",\n")
        sb.append("    \"countryCallingCode\": ").append(quote(payload.preferences.countryCallingCode)).append("\n")
        sb.append("  },\n")
        sb.append("  \"blockedRules\": [")
        if (payload.blockedRules.isNotEmpty()) sb.append("\n")
        payload.blockedRules.forEachIndexed { idx, rule ->
            sb.append("    {")
            sb.append("\"prefixOrNumber\": ").append(quote(rule.prefixOrNumber)).append(", ")
            sb.append("\"label\": ").append(quote(rule.label)).append(", ")
            sb.append("\"isEnabled\": ").append(rule.isEnabled)
            sb.append("}")
            if (idx < payload.blockedRules.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append(if (payload.blockedRules.isNotEmpty()) "  ],\n" else "],\n")
        sb.append("  \"allowedNumbers\": [")
        if (payload.allowedNumbers.isNotEmpty()) sb.append("\n")
        payload.allowedNumbers.forEachIndexed { idx, item ->
            sb.append("    {")
            sb.append("\"phoneNumber\": ").append(quote(item.phoneNumber)).append(", ")
            sb.append("\"label\": ").append(quote(item.label)).append(", ")
            sb.append("\"createdAt\": ").append(item.createdAt)
            sb.append("}")
            if (idx < payload.allowedNumbers.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append(if (payload.allowedNumbers.isNotEmpty()) "  ]\n" else "]\n")
        sb.append("}\n")
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    override fun decode(rawJson: String): BackupPayload {
        val root = MiniJsonParser(rawJson).parseObject()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt()
            ?: BackupPayload.CURRENT_SCHEMA_VERSION
        val exportedAtMillis = (root["exportedAtMillis"] as? Number)?.toLong() ?: 0L

        val prefsMap = root["preferences"] as? Map<String, Any?> ?: emptyMap()
        val preferences = ProtectionPreferences(
            blockUnknownNumbers = prefsMap["blockUnknownNumbers"] as? Boolean ?: false,
            allowRepeatedCalls = prefsMap["allowRepeatedCalls"] as? Boolean ?: false,
            blockInternationalCalls = prefsMap["blockInternationalCalls"] as? Boolean ?: false,
            countryCallingCode = PhoneNumberNormalizer.normalizeCountryCode(
                prefsMap["countryCallingCode"] as? String ?: ProtectionPreferences.DEFAULT_COUNTRY_CODE
            )
        )

        val rulesRaw = root["blockedRules"] as? List<Any?> ?: emptyList()
        val blockedRules = rulesRaw.mapNotNull { entry ->
            val obj = entry as? Map<String, Any?> ?: return@mapNotNull null
            val prefix = obj["prefixOrNumber"] as? String ?: return@mapNotNull null
            val label = obj["label"] as? String ?: ""
            val isEnabled = obj["isEnabled"] as? Boolean ?: true
            BlockedRule(prefixOrNumber = prefix, label = label, isEnabled = isEnabled)
        }

        val allowedRaw = root["allowedNumbers"] as? List<Any?> ?: emptyList()
        val allowedNumbers = allowedRaw.mapNotNull { entry ->
            val obj = entry as? Map<String, Any?> ?: return@mapNotNull null
            val phone = obj["phoneNumber"] as? String ?: return@mapNotNull null
            val label = obj["label"] as? String ?: ""
            val createdAt = (obj["createdAt"] as? Number)?.toLong() ?: 0L
            AllowedNumber(phoneNumber = phone, label = label, createdAt = createdAt)
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAtMillis,
            preferences = preferences,
            blockedRules = blockedRules,
            allowedNumbers = allowedNumbers
        )
    }

    private fun quote(value: String): String {
        val out = StringBuilder("\"")
        for (ch in value) {
            when (ch) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> out.append(ch)
            }
        }
        out.append('"')
        return out.toString()
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                map[key] = parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("JSON inválido en posición $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                skipWhitespace()
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Arreglo JSON inválido en posición $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Token inesperado '$ch' en posición $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Escape incompleto")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Cadena JSON sin cierre")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: throw IllegalArgumentException("Número inválido: $raw")
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Se esperaba '$expected' en posición $pos")
            }
            pos++
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) {
                throw IllegalArgumentException("Se esperaba '$lit' en posición $pos")
            }
            pos += lit.length
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char {
            if (pos >= src.length) throw IllegalArgumentException("Fin inesperado de JSON")
            return src[pos]
        }
    }
}
