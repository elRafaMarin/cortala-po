package cl.raphology.cortala.domain.model

/**
 * Información técnica del dispositivo y entorno de ejecución relevante para el filtrado de llamadas.
 */
data class DeviceInfo(
    val brand: String,
    val model: String,
    val displayName: String,
    val osName: String,
    val osVersion: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatch: String,
    val isXiaomiFamily: Boolean,
    val isBatteryUnrestricted: Boolean,
    val cpuAbi: String,
    val deviceCodename: String,
    val appVersion: String
)
