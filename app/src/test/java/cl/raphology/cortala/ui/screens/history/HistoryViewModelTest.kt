package cl.raphology.cortala.ui.screens.history

import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.model.BulkImportResult
import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import cl.raphology.cortala.domain.usecase.ManageAllowedNumbersUseCase
import cl.raphology.cortala.domain.usecase.ManageHistoryUseCase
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
class HistoryViewModelTest {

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
    fun `selectFilter TODAY filtra solo llamadas desde inicio del dia y mantiene totalCount`() = runTest(testDispatcher) {
        val dayStart = 1_000_000L
        val fakeRepo = FakeHistoryRepository(
            initialLogs = listOf(
                BlockedCallLog(id = 2, phoneNumber = "+56443262626", timestamp = dayStart + 5_000L, reason = "Hoy"),
                BlockedCallLog(id = 1, phoneNumber = "600123456", timestamp = dayStart - 50_000L, reason = "Ayer")
            )
        )
        val viewModel = HistoryViewModel(
            manageHistoryUseCase = ManageHistoryUseCase(fakeRepo),
            manageAllowedNumbersUseCase = ManageAllowedNumbersUseCase(fakeRepo),
            startOfDayMillisProvider = { dayStart }
        )

        val collectJob = launch { viewModel.uiState.collect() }

        assertEquals(HistoryFilter.ALL, viewModel.uiState.value.selectedFilter)
        assertEquals(2, viewModel.uiState.value.totalCount)
        assertEquals(1, viewModel.uiState.value.todayCount)
        assertEquals(2, viewModel.uiState.value.logs.size)

        viewModel.selectFilter(HistoryFilter.TODAY)
        assertEquals(HistoryFilter.TODAY, viewModel.uiState.value.selectedFilter)
        assertEquals(1, viewModel.uiState.value.logs.size)
        assertEquals("+56443262626", viewModel.uiState.value.logs.single().phoneNumber)
        assertEquals(2, viewModel.uiState.value.totalCount)

        viewModel.selectFilter(HistoryFilter.ALL)
        assertEquals(2, viewModel.uiState.value.logs.size)

        collectJob.cancel()
    }

    private class FakeHistoryRepository(initialLogs: List<BlockedCallLog>) : CallBlockerRepository {
        private val logsFlow = MutableStateFlow(initialLogs)
        private val emptyRules = MutableStateFlow<List<BlockedRule>>(emptyList())
        private val emptyAllowed = MutableStateFlow<List<AllowedNumber>>(emptyList())
        private val prefs = MutableStateFlow(ProtectionPreferences())

        override val allRules: Flow<List<BlockedRule>> = emptyRules
        override val enabledRulesCount: Flow<Int> = emptyRules.map { 0 }
        override val allAllowedNumbers: Flow<List<AllowedNumber>> = emptyAllowed
        override val allowedNumbersCount: Flow<Int> = emptyAllowed.map { 0 }
        override val allLogs: Flow<List<BlockedCallLog>> = logsFlow
        override val totalBlockedCount: Flow<Int> = logsFlow.map { it.size }
        override val blockUnknownNumbers: Flow<Boolean> = prefs.map { it.blockUnknownNumbers }
        override val protectionPreferences: Flow<ProtectionPreferences> = prefs
        override fun observeBlockedCountSince(startOfDayMillis: Long): Flow<Int> =
            logsFlow.map { list -> list.count { it.timestamp >= startOfDayMillis } }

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
        override suspend fun addRule(rawPrefixOrNumber: String, rawLabel: String, isEnabled: Boolean) = AddRuleResult.Invalid
        override suspend fun restoreRule(rule: BlockedRule) {}
        override suspend fun importBulkRules(rawText: String, rawLabel: String) = BulkImportResult(0, 0, 0)
        override suspend fun setRuleEnabled(ruleId: Int, isEnabled: Boolean) {}
        override suspend fun deleteRule(rule: BlockedRule) {}
        override suspend fun addAllowedNumber(rawPhoneNumber: String, rawLabel: String) = AddRuleResult.Added
        override suspend fun restoreAllowedNumber(allowedNumber: AllowedNumber) {}
        override suspend fun deleteAllowedNumber(allowedNumber: AllowedNumber) {}
        override suspend fun hasRecentBlockedCall(phoneNumber: String, sinceMillis: Long) = false
        override suspend fun recordBlockedCall(phoneNumber: String, reason: String, timestamp: Long) {}
        override suspend fun clearAllLogs() { logsFlow.value = emptyList() }
    }
}
