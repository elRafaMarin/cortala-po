package cl.raphology.cortala.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad Room para números permitidos explícitamente (Lista Blanca / Excepciones).
 */
@Entity(tableName = "allowed_numbers")
data class AllowedNumberEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val phoneNumber: String,
    val label: String,
    val createdAt: Long
)
