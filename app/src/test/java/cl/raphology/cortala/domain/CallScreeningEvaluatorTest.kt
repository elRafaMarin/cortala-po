package cl.raphology.cortala.domain

import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallScreeningEvaluatorTest {

    @Test
    fun `regla de prefijo tiene prioridad incluso si el numero esta en contactos`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = {
                listOf(BlockedRule(id = 1, prefixOrNumber = "809", label = "Spam", isEnabled = true))
            },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.FOUND }
        )

        val decision = evaluator.evaluate("+56 809 123 456")
        assertTrue(decision is ScreeningDecision.Block)
        val block = decision as ScreeningDecision.Block
        assertEquals("+56809123456", block.loggedPhoneNumber)
        assertEquals("Prefijo/Número bloqueado: 809", block.reason)
    }

    @Test
    fun `regla deshabilitada no bloquea llamada conocida`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = {
                listOf(BlockedRule(id = 1, prefixOrNumber = "809", label = "Spam", isEnabled = false))
            },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.FOUND }
        )

        val decision = evaluator.evaluate("+56 809 123 456")
        assertEquals(ScreeningDecision.Allow, decision)
    }

    @Test
    fun `numero desconocido fuera de contactos se bloquea cuando el interruptor esta activo`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.NOT_FOUND }
        )

        val decision = evaluator.evaluate("+56 9 4444 5555")
        assertTrue(decision is ScreeningDecision.Block)
        val block = decision as ScreeningDecision.Block
        assertEquals("+56944445555", block.loggedPhoneNumber)
        assertEquals("Número no registrado en contactos", block.reason)
    }

    @Test
    fun `numero privado nulo se bloquea solo si bloqueo de desconocidos esta activo`() = runTest {
        val evaluatorBlocked = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.FOUND }
        )
        val blocked = evaluatorBlocked.evaluate(null)
        assertTrue(blocked is ScreeningDecision.Block)
        assertEquals("Número privado / oculto", (blocked as ScreeningDecision.Block).loggedPhoneNumber)
        assertEquals("Número no registrado en contactos", blocked.reason)

        val evaluatorAllowed = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { false },
            contactLookup = ContactLookup { ContactLookupResult.NOT_FOUND }
        )
        assertEquals(ScreeningDecision.Allow, evaluatorAllowed.evaluate(""))
    }

    @Test
    fun `si falta permiso de contactos falla de forma segura permitiendo la llamada`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.PERMISSION_MISSING_OR_ERROR }
        )

        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("+56 9 8765 4321"))
    }

    @Test
    fun `regla +5644 bloquea inmediatamente +56443262626 y variantes locales`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = {
                listOf(
                    BlockedRule(
                        id = 1,
                        prefixOrNumber = "+5644",
                        label = "Spam +5644",
                        isEnabled = true
                    )
                )
            },
            isBlockUnknownEnabled = { false },
            contactLookup = ContactLookup { ContactLookupResult.FOUND }
        )

        val blockFull = evaluator.evaluate("+56443262626") as ScreeningDecision.Block
        assertEquals("+56443262626", blockFull.loggedPhoneNumber)
        assertEquals("Prefijo/Número bloqueado: +5644", blockFull.reason)

        val blockNoPlus = evaluator.evaluate("56443262626") as ScreeningDecision.Block
        assertEquals("56443262626", blockNoPlus.loggedPhoneNumber)
        assertEquals("Prefijo/Número bloqueado: +5644", blockNoPlus.reason)

        val blockLocal = evaluator.evaluate("443262626") as ScreeningDecision.Block
        assertEquals("443262626", blockLocal.loggedPhoneNumber)
        assertEquals("Prefijo/Número bloqueado: +5644", blockLocal.reason)

        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("+56 9 4444 1234"))
        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("+56 2 2444 1234"))
    }

    @Test
    fun `lista blanca tiene prioridad sobre lista negra y bloqueo de desconocidos`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = {
                listOf(BlockedRule(id = 1, prefixOrNumber = "+5644", label = "Spam", isEnabled = true))
            },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.NOT_FOUND },
            getAllowedNumbers = {
                listOf(AllowedNumber(id = 1, phoneNumber = "+56 44 326 2626", label = "Excepción"))
            }
        )

        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("+56443262626"))
        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("443262626"))
    }

    @Test
    fun `llamada repetida dentro de 3 minutos deja pasar desconocido si esta activo`() = runTest {
        val now = 1_000_000L
        val evaluatorAllowRepeat = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.NOT_FOUND },
            isAllowRepeatedCallsEnabled = { true },
            hasRecentBlockedCall = { phone, since ->
                phone == "+56988887777" && since == now - CallScreeningEvaluator.REPEATED_CALL_WINDOW_MS
            },
            currentTimeMillis = { now }
        )
        assertEquals(ScreeningDecision.Allow, evaluatorAllowRepeat.evaluate("+56 9 8888 7777"))

        val evaluatorFirstAttempt = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { true },
            contactLookup = ContactLookup { ContactLookupResult.NOT_FOUND },
            isAllowRepeatedCallsEnabled = { true },
            hasRecentBlockedCall = { _, _ -> false },
            currentTimeMillis = { now }
        )
        val blocked = evaluatorFirstAttempt.evaluate("+56 9 8888 7777") as ScreeningDecision.Block
        assertEquals(CallScreeningEvaluator.REASON_UNKNOWN_NUMBER, blocked.reason)
    }

    @Test
    fun `bloqueo internacional rechaza extranjeros fuera de contactos y permite locales o contactos`() = runTest {
        val evaluator = CallScreeningEvaluator(
            getActiveRules = { emptyList() },
            isBlockUnknownEnabled = { false },
            contactLookup = ContactLookup { phone ->
                if (phone == "+14155550100") ContactLookupResult.FOUND else ContactLookupResult.NOT_FOUND
            },
            isBlockInternationalEnabled = { true },
            getCountryCallingCode = { "+56" }
        )

        val blockedForeign = evaluator.evaluate("+54 9 11 5555 1234") as ScreeningDecision.Block
        assertEquals(CallScreeningEvaluator.REASON_INTERNATIONAL_CALL, blockedForeign.reason)

        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("+1 415 555 0100"))
        assertEquals(ScreeningDecision.Allow, evaluator.evaluate("+56 9 8765 4321"))
    }
}
