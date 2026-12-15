package cl.raphology.cortala.data.backup

import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BackupPayload
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.ProtectionPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupSerializerTest {

    private val serializer = JsonBackupSerializer()

    @Test
    fun `encode y decode preservan preferencias reglas y lista blanca`() {
        val original = BackupPayload(
            schemaVersion = 1,
            exportedAtMillis = 1765800000000L,
            preferences = ProtectionPreferences(
                blockUnknownNumbers = true,
                allowRepeatedCalls = true,
                blockInternationalCalls = true,
                countryCallingCode = "+56"
            ),
            blockedRules = listOf(
                BlockedRule(prefixOrNumber = "+5644", label = "Spam \"Call Center\"", isEnabled = true),
                BlockedRule(prefixOrNumber = "600", label = "Cobranza", isEnabled = false)
            ),
            allowedNumbers = listOf(
                AllowedNumber(phoneNumber = "+56987654321", label = "Clínica", createdAt = 1765700000000L)
            )
        )

        val json = serializer.encode(original)
        val decoded = serializer.decode(json)

        assertEquals(original.schemaVersion, decoded.schemaVersion)
        assertEquals(original.exportedAtMillis, decoded.exportedAtMillis)
        assertEquals(original.preferences, decoded.preferences)
        assertEquals(2, decoded.blockedRules.size)
        assertEquals("+5644", decoded.blockedRules[0].prefixOrNumber)
        assertEquals("Spam \"Call Center\"", decoded.blockedRules[0].label)
        assertTrue(decoded.blockedRules[0].isEnabled)
        assertFalse(decoded.blockedRules[1].isEnabled)
        assertEquals(1, decoded.allowedNumbers.size)
        assertEquals("+56987654321", decoded.allowedNumbers[0].phoneNumber)
        assertEquals("Clínica", decoded.allowedNumbers[0].label)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode lanza excepcion ante JSON corrupto`() {
        serializer.decode("{ invalid json")
    }
}
