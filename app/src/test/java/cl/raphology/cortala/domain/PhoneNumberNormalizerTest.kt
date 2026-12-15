package cl.raphology.cortala.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    @Test
    fun `normalizeChile limpia espacios guiones y remueve +56`() {
        val result = PhoneNumberNormalizer.normalizeChile("+56 9 8765-4321")
        assertEquals("+56987654321", result.originalCleaned)
        assertEquals("987654321", result.withoutCountryCode)
    }

    @Test
    fun `normalizeChile remueve prefijo 56 sin signo mas`() {
        val result = PhoneNumberNormalizer.normalizeChile("56 809 123 456")
        assertEquals("56809123456", result.originalCleaned)
        assertEquals("809123456", result.withoutCountryCode)
    }

    @Test
    fun `matchesRule detecta prefijos 809 600 2 y 32 con o sin +56`() {
        val incoming809 = PhoneNumberNormalizer.normalizeChile("+56 809 555 111")
        assertTrue(PhoneNumberNormalizer.matchesRule(incoming809, "809"))

        val incoming600 = PhoneNumberNormalizer.normalizeChile("600-123-4567")
        assertTrue(PhoneNumberNormalizer.matchesRule(incoming600, "600"))

        val incomingSantiago = PhoneNumberNormalizer.normalizeChile("+56 2 2481 9900")
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingSantiago, "2"))

        val incomingValpo = PhoneNumberNormalizer.normalizeChile("56322123456")
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingValpo, "32"))
    }

    @Test
    fun `matchesRule evita falsos positivos entre movil 9 y codigo area 2`() {
        val mobileStartingWith92 = PhoneNumberNormalizer.normalizeChile("+56 9 2345 6789")
        assertFalse(PhoneNumberNormalizer.matchesRule(mobileStartingWith92, "2"))
        assertFalse(PhoneNumberNormalizer.matchesRule(mobileStartingWith92, "560"))
    }

    @Test
    fun `matchesRule coincide numero completo guardado con +56 contra llamada sin codigo pais`() {
        val incomingLocal = PhoneNumberNormalizer.normalizeChile("987654321")
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingLocal, "+56 9 8765 4321"))
    }

    @Test
    fun `matchesRule detecta prefijo +5644 en +56443262626 con o sin codigo pais`() {
        val incomingFull = PhoneNumberNormalizer.normalizeChile("+56443262626")
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingFull, "+5644"))

        val incomingNoPlus = PhoneNumberNormalizer.normalizeChile("56443262626")
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingNoPlus, "+5644"))

        val incomingLocal = PhoneNumberNormalizer.normalizeChile("443262626")
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingLocal, "+5644"))

        val mobileWith44Inside = PhoneNumberNormalizer.normalizeChile("+56 9 4444 1234")
        assertFalse(PhoneNumberNormalizer.matchesRule(mobileWith44Inside, "+5644"))

        val landlineWith44Inside = PhoneNumberNormalizer.normalizeChile("+56 2 2444 1234")
        assertFalse(PhoneNumberNormalizer.matchesRule(landlineWith44Inside, "+5644"))
        assertFalse(PhoneNumberNormalizer.matchesRule(mobileWith44Inside, "44"))

        assertTrue(PhoneNumberNormalizer.matchesRule(incomingFull, "44"))
        assertTrue(PhoneNumberNormalizer.matchesRule(incomingLocal, "56443262626"))
    }

    @Test
    fun `parseBulkInput separa comas saltos de linea deduplica y cuenta invalidos`() {
        val raw = "809, 600\n+56 9 1111-2222; 809\ntexto_invalido"
        val parsed = PhoneNumberNormalizer.parseBulkInput(raw)
        assertEquals(listOf("809", "600", "+56911112222"), parsed.validEntries)
        assertEquals(1, parsed.invalidCount)
    }

    @Test
    fun `sanitizeRuleInput rechaza entradas vacias o sin digitos`() {
        assertNull(PhoneNumberNormalizer.sanitizeRuleInput("   "))
        assertNull(PhoneNumberNormalizer.sanitizeRuleInput("+"))
        assertNull(PhoneNumberNormalizer.sanitizeRuleInput("abc"))
        assertEquals("+56912345678", PhoneNumberNormalizer.sanitizeRuleInput("+56 9 1234 5678"))
    }
}
