package cl.raphology.cortala.domain

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import cl.raphology.cortala.domain.usecase.ManageRulesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ManageRulesUseCaseTest {

    private lateinit var fakeRepository: FakeCallBlockerRepository
    private lateinit var useCase: ManageRulesUseCase

    @Before
    fun setUp() {
        fakeRepository = FakeCallBlockerRepository()
        useCase = ManageRulesUseCase(fakeRepository)
    }

    @Test
    fun `add retorna Added Duplicate e Invalid segun corresponda`() = runTest {
        val addedResult = useCase.add("+56 44", "Prefijo +5644")
        assertEquals(AddRuleResult.Added, addedResult)

        val duplicateResult = useCase.add("+5644", "Repetido")
        assertEquals(AddRuleResult.Duplicate, duplicateResult)

        val invalidBlank = useCase.add("   ", "Vacio")
        assertEquals(AddRuleResult.Invalid, invalidBlank)

        val invalidText = useCase.add("abc-spam", "Texto")
        assertEquals(AddRuleResult.Invalid, invalidText)

        val rules = useCase.observeAll().first()
        assertEquals(1, rules.size)
        assertEquals("+5644", rules.first().prefixOrNumber)
        assertEquals("Prefijo +5644", rules.first().label)
        assertTrue(rules.first().isEnabled)
    }

    @Test
    fun `importBulk procesa comas saltos de linea duplicados e invalidos`() = runTest {
        useCase.add("809", "Existente")

        val rawBulk = "809, +56 44\n600; +56 44\nno_valido\n+"
        val result = useCase.importBulk(rawBulk, "Carga masiva")

        assertEquals(2, result.insertedCount)
        assertEquals(1, result.duplicateCount)
        assertEquals(2, result.invalidCount)

        val rules = useCase.observeAll().first()
        assertEquals(listOf("809", "+5644", "600"), rules.map { it.prefixOrNumber })
    }

    @Test
    fun `setEnabled actualiza el estado habilitado de la regla`() = runTest {
        useCase.add("600", "Comercial")
        val initialRule = useCase.observeAll().first().single()
        assertTrue(initialRule.isEnabled)

        useCase.setEnabled(initialRule.id, false)
        val disabledRule = useCase.observeAll().first().single()
        assertFalse(disabledRule.isEnabled)

        useCase.setEnabled(initialRule.id, true)
        val reEnabledRule = useCase.observeAll().first().single()
        assertTrue(reEnabledRule.isEnabled)
    }

    @Test
    fun `delete y restore eliminan y recuperan la regla`() = runTest {
        useCase.add("+56443262626", "Spam conocido")
        val savedRule = useCase.observeAll().first().single()

        useCase.delete(savedRule)
        assertTrue(useCase.observeAll().first().isEmpty())

        useCase.restore(savedRule)
        val restoredRules = useCase.observeAll().first()
        assertEquals(1, restoredRules.size)
        assertEquals("+56443262626", restoredRules.first().prefixOrNumber)
        assertEquals("Spam conocido", restoredRules.first().label)
        assertTrue(restoredRules.first().isEnabled)
    }

    private class FakeCallBlockerRepository : CallBlockerRepository {

        private var nextRuleId = 1
        private var nextAllowedId = 1
        private var nextLogId = 1

        private val rulesFlow = MutableStateFlow<List<BlockedRule>>(emptyList())
        private val allowedFlow = MutableStateFlow<List<AllowedNumber>>(emptyList())
        private val logsFlow = MutableStateFlow<List<BlockedCallLog>>(emptyList())
        private val prefsFlow = MutableStateFlow(ProtectionPreferences())

        override val allRules: Flow<List<BlockedRule>> = rulesFlow
        override val enabledRulesCount: Flow<Int> = rulesFlow.map { list ->
            list.count { it.isEnabled }
        }
        override val allAllowedNumbers: Flow<List<AllowedNumber>> = allowedFlow
        override val allowedNumbersCount: Flow<Int> = allowedFlow.map { it.size }
        override val allLogs: Flow<List<BlockedCallLog>> = logsFlow
        override val totalBlockedCount: Flow<Int> = logsFlow.map { it.size }
        override val blockUnknownNumbers: Flow<Boolean> = prefsFlow.map { it.blockUnknownNumbers }
        override val protectionPreferences: Flow<ProtectionPreferences> = prefsFlow

        override fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int> {
            return logsFlow.map { logs -> logs.count { it.timestamp >= startOfDayMillis } }
        }

        override suspend fun getProtectionPreferences(): ProtectionPreferences = prefsFlow.value

        override suspend fun setBlockUnknownEnabled(enabled: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(blockUnknownNumbers = enabled)
        }

        override suspend fun setAllowRepeatedCallsEnabled(enabled: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(allowRepeatedCalls = enabled)
        }

        override suspend fun setBlockInternationalCallsEnabled(enabled: Boolean) {
            prefsFlow.value = prefsFlow.value.copy(blockInternationalCalls = enabled)
        }

        override suspend fun setCountryCallingCode(rawCode: String) {
            prefsFlow.value = prefsFlow.value.copy(
                countryCallingCode = PhoneNumberNormalizer.normalizeCountryCode(rawCode)
            )
        }

        override suspend fun updateProtectionPreferences(preferences: ProtectionPreferences) {
            prefsFlow.value = preferences
        }

        override suspend fun isBlockUnknownEnabled(): Boolean = prefsFlow.value.blockUnknownNumbers

        override suspend fun getEnabledRules(): List<BlockedRule> {
            return rulesFlow.value.filter { it.isEnabled }
        }

        override suspend fun getAllRulesSnapshot(): List<BlockedRule> = rulesFlow.value

        override suspend fun getAllAllowedNumbersSnapshot(): List<AllowedNumber> = allowedFlow.value

        override suspend fun addRule(
            rawPrefixOrNumber: String,
            rawLabel: String,
            isEnabled: Boolean
        ): AddRuleResult {
            val sanitized = PhoneNumberNormalizer.sanitizeRuleInput(rawPrefixOrNumber)
                ?: return AddRuleResult.Invalid

            val existing = rulesFlow.value
                .mapNotNull { PhoneNumberNormalizer.sanitizeRuleInput(it.prefixOrNumber) }
                .toSet()

            if (sanitized in existing) {
                return AddRuleResult.Duplicate
            }

            val cleanLabel = rawLabel.trim().ifEmpty {
                if (sanitized.length <= 4) "Prefijo $sanitized" else "Número bloqueado"
            }

            rulesFlow.value = rulesFlow.value + BlockedRule(
                id = nextRuleId++,
                prefixOrNumber = sanitized,
                label = cleanLabel,
                isEnabled = isEnabled
            )
            return AddRuleResult.Added
        }

        override suspend fun restoreRule(rule: BlockedRule) {
            rulesFlow.value = rulesFlow.value + rule.copy(id = nextRuleId++)
        }

        override suspend fun importBulkRules(rawText: String, rawLabel: String): BulkImportResult {
            val parsed = PhoneNumberNormalizer.parseBulkInput(rawText)
            if (parsed.validEntries.isEmpty()) {
                return BulkImportResult(
                    insertedCount = 0,
                    duplicateCount = 0,
                    invalidCount = parsed.invalidCount
                )
            }

            val existing = rulesFlow.value
                .mapNotNull { PhoneNumberNormalizer.sanitizeRuleInput(it.prefixOrNumber) }
                .toSet()

            val newEntries = parsed.validEntries.filterNot { it in existing }
            val duplicateCount = parsed.validEntries.size - newEntries.size
            val commonLabel = rawLabel.trim()

            if (newEntries.isNotEmpty()) {
                val addedRules = newEntries.map { entry ->
                    BlockedRule(
                        id = nextRuleId++,
                        prefixOrNumber = entry,
                        label = commonLabel.ifEmpty {
                            if (entry.length <= 4) "Prefijo $entry" else "Número bloqueado"
                        },
                        isEnabled = true
                    )
                }
                rulesFlow.value = rulesFlow.value + addedRules
            }

            return BulkImportResult(
                insertedCount = newEntries.size,
                duplicateCount = duplicateCount,
                invalidCount = parsed.invalidCount
            )
        }

        override suspend fun setRuleEnabled(ruleId: Int, isEnabled: Boolean) {
            rulesFlow.value = rulesFlow.value.map { rule ->
                if (rule.id == ruleId) rule.copy(isEnabled = isEnabled) else rule
            }
        }

        override suspend fun deleteRule(rule: BlockedRule) {
            rulesFlow.value = rulesFlow.value.filterNot { it.id == rule.id }
        }

        override suspend fun addAllowedNumber(rawPhoneNumber: String, rawLabel: String): AddRuleResult {
            val sanitized = PhoneNumberNormalizer.sanitizeRuleInput(rawPhoneNumber)
                ?: return AddRuleResult.Invalid
            val country = prefsFlow.value.countryCallingCode
            val norm = PhoneNumberNormalizer.normalize(sanitized, country)
            if (allowedFlow.value.any { PhoneNumberNormalizer.matchesExactNumber(norm, it.phoneNumber, country) }) {
                return AddRuleResult.Duplicate
            }
            allowedFlow.value = allowedFlow.value + AllowedNumber(
                id = nextAllowedId++,
                phoneNumber = sanitized,
                label = rawLabel.trim().ifEmpty { "Número permitido" },
                createdAt = System.currentTimeMillis()
            )
            return AddRuleResult.Added
        }

        override suspend fun restoreAllowedNumber(allowedNumber: AllowedNumber) {
            allowedFlow.value = allowedFlow.value + allowedNumber.copy(id = nextAllowedId++)
        }

        override suspend fun deleteAllowedNumber(allowedNumber: AllowedNumber) {
            allowedFlow.value = allowedFlow.value.filterNot { it.id == allowedNumber.id }
        }

        override suspend fun hasRecentBlockedCall(phoneNumber: String, sinceMillis: Long): Boolean {
            return logsFlow.value.any { it.phoneNumber == phoneNumber && it.timestamp >= sinceMillis }
        }

        override suspend fun recordBlockedCall(
            phoneNumber: String,
            reason: String,
            timestamp: Long
        ) {
            logsFlow.value = logsFlow.value + BlockedCallLog(
                id = nextLogId++,
                phoneNumber = phoneNumber,
                timestamp = timestamp,
                reason = reason
            )
        }

        override suspend fun clearAllLogs() {
            logsFlow.value = emptyList()
        }
    }
}
