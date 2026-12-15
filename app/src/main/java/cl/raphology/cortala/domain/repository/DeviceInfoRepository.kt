package cl.raphology.cortala.domain.repository

import cl.raphology.cortala.domain.model.DeviceInfo

/**
 * Contrato puro para consultar la información técnica del dispositivo.
 */
interface DeviceInfoRepository {
    suspend fun getDeviceInfo(): DeviceInfo
}
