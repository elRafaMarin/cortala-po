package cl.raphology.cortala.domain.model

/**
 * Representación portable de respaldo local en JSON (sin historial sensible ni datos en la nube).
 */
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val preferences: ProtectionPreferences,
    val blockedRules: List<BlockedRule>,
    val allowedNumbers: List<AllowedNumber>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/**
 * Resultado de importar un respaldo JSON en el dispositivo.
 */
data class RestoreBackupResult(
    val addedRules: Int,
    val skippedRules: Int,
    val addedAllowedNumbers: Int,
    val skippedAllowedNumbers: Int,
    val preferencesRestored: Boolean
)
