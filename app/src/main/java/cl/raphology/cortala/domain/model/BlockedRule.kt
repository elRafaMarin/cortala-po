package cl.raphology.cortala.domain.model

/**
 * Regla de bloqueo configurada por el usuario (prefijo comercial, código de área o número específico).
 */
data class BlockedRule(
    val id: Int = 0,
    val prefixOrNumber: String,
    val label: String,
    val isEnabled: Boolean = true
)
