package cl.raphology.cortala.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Registro histórico de cada llamada bloqueada por el servicio de filtrado.
 */
@Entity(tableName = "blocked_call_logs")
data class BlockedCallLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val phoneNumber: String,
    val timestamp: Long,
    val reason: String
)
