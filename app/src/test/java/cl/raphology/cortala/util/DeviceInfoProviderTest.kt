package cl.raphology.cortala.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInfoProviderTest {

    @Test
    fun `formatDeviceDisplayName evita duplicar marca cuando el modelo ya la incluye`() {
        val result = DeviceInfoProvider.formatDeviceDisplayName(
            brand = "Xiaomi",
            manufacturer = "Xiaomi",
            model = "Xiaomi 14T Pro"
        )
        assertEquals("Xiaomi 14T Pro", result)

        val redmiResult = DeviceInfoProvider.formatDeviceDisplayName(
            brand = "redmi",
            manufacturer = "Xiaomi",
            model = "Redmi Note 13 Pro"
        )
        assertEquals("Redmi Note 13 Pro", redmiResult)
    }

    @Test
    fun `formatDeviceDisplayName concatena marca y codigo de modelo cuando no hay duplicado`() {
        val result = DeviceInfoProvider.formatDeviceDisplayName(
            brand = "Xiaomi",
            manufacturer = "Xiaomi",
            model = "2407FPN8EG"
        )
        assertEquals("Xiaomi 2407FPN8EG", result)

        val lowercaseBrand = DeviceInfoProvider.formatDeviceDisplayName(
            brand = "xiaomi",
            manufacturer = "Xiaomi",
            model = "2407FPN8EG"
        )
        assertEquals("Xiaomi 2407FPN8EG", lowercaseBrand)
    }

    @Test
    fun `formatDeviceDisplayName maneja marca o modelo vacios`() {
        assertEquals(
            "Google Pixel 9",
            DeviceInfoProvider.formatDeviceDisplayName(
                brand = "",
                manufacturer = "google",
                model = "Pixel 9"
            )
        )
        assertEquals(
            "Samsung",
            DeviceInfoProvider.formatDeviceDisplayName(
                brand = "samsung",
                manufacturer = "samsung",
                model = ""
            )
        )
    }

    @Test
    fun `resolveOemOs detecta HyperOS desde ro_mi_os_version_name con prioridad`() {
        val result = DeviceInfoProvider.resolveOemOs(
            brand = "Xiaomi",
            manufacturer = "Xiaomi",
            hyperOsVersion = " OS2.0.102.0.VNNMIXM ",
            hyperOsIncremental = "OS2.0.1.0",
            miuiVersion = "V14.0.5.0"
        )
        assertEquals("HyperOS" to "OS2.0.102.0.VNNMIXM", result)
    }

    @Test
    fun `resolveOemOs usa fallback incremental de HyperOS cuando version name falta`() {
        val result = DeviceInfoProvider.resolveOemOs(
            brand = "Redmi",
            manufacturer = "Xiaomi",
            hyperOsVersion = "  ",
            hyperOsIncremental = "OS1.0.8.0.UNNMIXM",
            miuiVersion = "V14.0.2.0"
        )
        assertEquals("HyperOS" to "OS1.0.8.0.UNNMIXM", result)
    }

    @Test
    fun `resolveOemOs usa fallback MIUI cuando no hay propiedades de HyperOS`() {
        val result = DeviceInfoProvider.resolveOemOs(
            brand = "POCO",
            manufacturer = "Xiaomi",
            hyperOsVersion = null,
            hyperOsIncremental = "",
            miuiVersion = "V14.0.6.0.TLFMIXM"
        )
        assertEquals("MIUI" to "V14.0.6.0.TLFMIXM", result)
    }

    @Test
    fun `resolveOemOs retorna Android en otras marcas o cuando no hay propiedades OEM`() {
        val samsungResult = DeviceInfoProvider.resolveOemOs(
            brand = "samsung",
            manufacturer = "samsung",
            hyperOsVersion = "OS2.0.102.0",
            hyperOsIncremental = "OS2.0.1.0",
            miuiVersion = "V14.0.5.0"
        )
        assertEquals("Android" to "", samsungResult)

        val xiaomiWithoutProps = DeviceInfoProvider.resolveOemOs(
            brand = "Xiaomi",
            manufacturer = "Xiaomi",
            hyperOsVersion = null,
            hyperOsIncremental = null,
            miuiVersion = null
        )
        assertEquals("Android" to "", xiaomiWithoutProps)
    }

    @Test
    fun `isXiaomiBrand reconoce xiaomi redmi y poco sin importar mayusculas`() {
        assertTrue(DeviceInfoProvider.isXiaomiBrand("xiaomi", "Xiaomi"))
        assertTrue(DeviceInfoProvider.isXiaomiBrand("REDMI", "Xiaomi"))
        assertTrue(DeviceInfoProvider.isXiaomiBrand("PoCo", "Xiaomi"))
        assertTrue(DeviceInfoProvider.isXiaomiBrand("  poco ", "unknown"))
        assertTrue(DeviceInfoProvider.isXiaomiBrand("Other", "  XIAOMI "))

        assertFalse(DeviceInfoProvider.isXiaomiBrand("Samsung", "samsung"))
        assertFalse(DeviceInfoProvider.isXiaomiBrand("Google", "Google"))
        assertFalse(DeviceInfoProvider.isXiaomiBrand("", ""))
    }
}
