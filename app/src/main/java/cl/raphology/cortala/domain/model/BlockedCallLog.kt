package cl.raphology.cortala.domain.model

/**
 * Registro histórico de cada llamada bloqueada por el servicio de filtrado.
 */
data class BlockedCallLog(
    val id: Int = 0,
    val phoneNumber: String,
    val timestamp: Long,
    val reason: String
)
