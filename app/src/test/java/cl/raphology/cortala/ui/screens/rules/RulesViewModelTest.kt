package cl.raphology.cortala.ui.screens.rules

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import cl.raphology.cortala.domain.usecase.ManageAllowedNumbersUseCase
import cl.raphology.cortala.domain.usecase.ManageRulesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RulesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selectTab cambia entre Lista Negra y Lista Blanca`() = runTest(testDispatcher) {
        val fakeRepo = FakeRulesRepository()
        val viewModel = RulesViewModel(
            manageRulesUseCase = ManageRulesUseCase(fakeRepo),
            manageAllowedNumbersUseCase = ManageAllowedNumbersUseCase(fakeRepo)
        )

        val collectJob = launch { viewModel.uiState.collect() }

        assertEquals(RulesTab.BLACKLIST, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(RulesTab.WHITELIST)
        assertEquals(RulesTab.WHITELIST, viewModel.uiState.value.selectedTab)

        viewModel.selectTab(RulesTab.BLACKLIST)
        assertEquals(RulesTab.BLACKLIST, viewModel.uiState.value.selectedTab)

        collectJob.cancel()
    }

    private class FakeRulesRepository : CallBlockerRepository {
        private val rulesFlow = MutableStateFlow<List<BlockedRule>>(emptyList())
        private val allowedFlow = MutableStateFlow<List<AllowedNumber>>(emptyList())
        private val logsFlow = MutableStateFlow<List<BlockedCallLog>>(emptyList())
        private val prefs = MutableStateFlow(ProtectionPreferences())

        override val allRules: Flow<List<BlockedRule>> = rulesFlow
        override val enabledRulesCount: Flow<Int> = rulesFlow.map { 0 }
        override val allAllowedNumbers: Flow<List<AllowedNumber>> = allowedFlow
        override val allowedNumbersCount: Flow<Int> = allowedFlow.map { 0 }
        override val allLogs: Flow<List<BlockedCallLog>> = logsFlow
        override val totalBlockedCount: Flow<Int> = logsFlow.map { 0 }
        override val blockUnknownNumbers: Flow<Boolean> = prefs.map { false }
        override val protectionPreferences: Flow<ProtectionPreferences> = prefs
        override fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int> = logsFlow.map { 0 }

        override suspend fun getProtectionPreferences() = prefs.value
        override suspend fun setBlockUnknownEnabled(enabled: Boolean) {}
        override suspend fun setAllowRepeatedCallsEnabled(enabled: Boolean) {}
        override suspend fun setBlockInternationalCallsEnabled(enabled: Boolean) {}
        override suspend fun setCountryCallingCode(rawCode: String) {}
        override suspend fun updateProtectionPreferences(preferences: ProtectionPreferences) {}
        override suspend fun isBlockUnknownEnabled() = false
        override suspend fun getEnabledRules() = emptyList<BlockedRule>()
        override suspend fun getAllRulesSnapshot() = emptyList<BlockedRule>()
        override suspend fun getAllAllowedNumbersSnapshot() = emptyList<AllowedNumber>()
        override suspend fun addRule(rawPrefixOrNumber: String, rawLabel: String, isEnabled: Boolean) = AddRuleResult.Added
        override suspend fun restoreRule(rule: BlockedRule) {}
        override suspend fun importBulkRules(rawText: String, rawLabel: String) = BulkImportResult(0, 0, 0)
        override suspend fun setRuleEnabled(ruleId: Int, isEnabled: Boolean) {}
        override suspend fun deleteRule(rule: BlockedRule) {}
        override suspend fun addAllowedNumber(rawPhoneNumber: String, rawLabel: String) = AddRuleResult.Added
        override suspend fun restoreAllowedNumber(allowedNumber: AllowedNumber) {}
        override suspend fun deleteAllowedNumber(allowedNumber: AllowedNumber) {}
        override suspend fun hasRecentBlockedCall(phoneNumber: String, sinceMillis: Long) = false
        override suspend fun recordBlockedCall(phoneNumber: String, reason: String, timestamp: Long) {}
        override suspend fun clearAllLogs() {}
    }
}
