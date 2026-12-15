package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.model.DeviceInfo
import cl.raphology.cortala.domain.repository.DeviceInfoRepository

/**
 * Caso de uso para obtener los detalles técnicos del dispositivo.
 */
class GetDeviceInfoUseCase(
    private val deviceInfoRepository: DeviceInfoRepository
) {
    suspend operator fun invoke(): DeviceInfo = deviceInfoRepository.getDeviceInfo()
}
