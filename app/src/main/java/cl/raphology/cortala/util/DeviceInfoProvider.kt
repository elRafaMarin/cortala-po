package cl.raphology.cortala.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import cl.raphology.cortala.domain.model.DeviceInfo

/**
 * Proveedor de metadatos del dispositivo y utilidades puras para detección de ROM (HyperOS/MIUI).
 */
object DeviceInfoProvider {

    private const val PROP_HYPEROS_VERSION_NAME = "ro.mi.os.version.name"
    private const val PROP_HYPEROS_VERSION_INCREMENTAL = "ro.mi.os.version.incremental"
    private const val PROP_MIUI_VERSION_NAME = "ro.miui.ui.version.name"
    private const val OS_HYPEROS = "HyperOS"
    private const val OS_MIUI = "MIUI"
    private const val OS_ANDROID = "Android"

    private val XIAOMI_FAMILY_BRANDS = setOf("xiaomi", "redmi", "poco")

    fun collect(context: Context): DeviceInfo {
        val brand = Build.BRAND.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        val androidVersion = Build.VERSION.RELEASE.orEmpty()

        val hyperOsVersion = readSystemProperty(PROP_HYPEROS_VERSION_NAME)
        val hyperOsIncremental = readSystemProperty(PROP_HYPEROS_VERSION_INCREMENTAL)
        val miuiVersion = readSystemProperty(PROP_MIUI_VERSION_NAME)

        val (osName, resolvedOsVersion) = resolveOemOs(
            brand = brand,
            manufacturer = manufacturer,
            hyperOsVersion = hyperOsVersion,
            hyperOsIncremental = hyperOsIncremental,
            miuiVersion = miuiVersion
        )

        val powerManager = context.getSystemService(PowerManager::class.java)
        val isBatteryUnrestricted =
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true

        return DeviceInfo(
            brand = brand,
            model = model,
            displayName = formatDeviceDisplayName(brand, manufacturer, model),
            osName = osName,
            osVersion = resolvedOsVersion.ifEmpty { androidVersion },
            androidVersion = androidVersion,
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty(),
            isXiaomiFamily = isXiaomiBrand(brand, manufacturer),
            isBatteryUnrestricted = isBatteryUnrestricted,
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            deviceCodename = Build.DEVICE.orEmpty(),
            appVersion = readAppVersion(context)
        )
    }

    fun isXiaomiBrand(brand: String, manufacturer: String): Boolean {
        val normalizedBrand = brand.trim().lowercase()
        val normalizedManufacturer = manufacturer.trim().lowercase()
        return normalizedBrand in XIAOMI_FAMILY_BRANDS ||
            normalizedManufacturer in XIAOMI_FAMILY_BRANDS
    }

    fun formatDeviceDisplayName(brand: String, manufacturer: String, model: String): String {
        val cleanBrand = brand.trim()
        val cleanManufacturer = manufacturer.trim()
        val cleanModel = model.trim()

        val rawPrefix = when {
            cleanBrand.isNotEmpty() && cleanBrand.equals(cleanManufacturer, ignoreCase = true) -> {
                if (cleanManufacturer.any { it.isUpperCase() }) cleanManufacturer else cleanBrand
            }
            cleanBrand.isNotEmpty() -> cleanBrand
            else -> cleanManufacturer
        }
        val prefix = rawPrefix.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase() else char.toString()
        }

        if (cleanModel.isEmpty()) return prefix
        if (prefix.isEmpty()) return cleanModel

        return if (cleanModel.startsWith(prefix, ignoreCase = true)) {
            cleanModel
        } else {
            "$prefix $cleanModel"
        }
    }

    fun resolveOemOs(
        brand: String,
        manufacturer: String,
        hyperOsVersion: String?,
        hyperOsIncremental: String?,
        miuiVersion: String?
    ): Pair<String, String> {
        if (!isXiaomiBrand(brand, manufacturer)) {
            return OS_ANDROID to ""
        }

        val cleanHyperOs = hyperOsVersion?.trim().orEmpty()
        if (cleanHyperOs.isNotEmpty()) {
            return OS_HYPEROS to cleanHyperOs
        }

        val cleanHyperOsIncremental = hyperOsIncremental?.trim().orEmpty()
        if (cleanHyperOsIncremental.isNotEmpty()) {
            return OS_HYPEROS to cleanHyperOsIncremental
        }

        val cleanMiui = miuiVersion?.trim().orEmpty()
        if (cleanMiui.isNotEmpty()) {
            return OS_MIUI to cleanMiui
        }

        return OS_ANDROID to ""
    }

    fun readSystemProperty(property: String): String? {
        if (property.isBlank()) return null
        return try {
            val process = ProcessBuilder("getprop", property)
                .redirectErrorStream(true)
                .start()
            val value = process.inputStream.bufferedReader().use { reader ->
                reader.readText().trim()
            }
            process.waitFor()
            value.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun readAppVersion(context: Context): String {
        return try {
            val packageManager = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(context.packageName, 0)
            }
            packageInfo.versionName.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
}
