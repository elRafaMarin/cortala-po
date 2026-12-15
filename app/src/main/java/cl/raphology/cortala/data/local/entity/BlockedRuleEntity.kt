package cl.raphology.cortala.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Regla de bloqueo configurada por el usuario (prefijo comercial, código de área o número específico).
 */
@Entity(tableName = "blocked_rules")
data class BlockedRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val prefixOrNumber: String,
    val label: String,
    val isEnabled: Boolean = true
)
