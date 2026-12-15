package cl.raphology.cortala.domain.repository

import cl.raphology.cortala.domain.model.BackupPayload

/**
 * Contrato para serializar y deserializar respaldos portables en formato JSON.
 */
interface BackupSerializer {
    fun encode(payload: BackupPayload): String
    fun decode(rawJson: String): BackupPayload
}
