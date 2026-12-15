package cl.raphology.cortala.domain.model

/**
 * Número permitido explícitamente (Lista Blanca / Excepción).
 * Se evalúa antes que las reglas de bloqueo y el filtro de desconocidos.
 */
data class AllowedNumber(
    val id: Int = 0,
    val phoneNumber: String,
    val label: String,
    val createdAt: Long = 0L
)
