package cl.raphology.cortala.domain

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
}
