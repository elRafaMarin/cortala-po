package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DashboardMetrics(
    val blockUnknownEnabled: Boolean,
    val allowRepeatedCallsEnabled: Boolean,
    val blockInternationalEnabled: Boolean,
    val countryCallingCode: String,
    val blockedTodayCount: Int,
    val totalBlockedCount: Int,
    val activeRulesCount: Int,
    val allowedNumbersCount: Int
)

/**
 * Observa en tiempo real las métricas y preferencias principales mostradas en el tablero inicial.
 */
class ObserveDashboardMetricsUseCase(
    private val repository: CallBlockerRepository
) {
    operator fun invoke(startOfDayMillis: Long): Flow<DashboardMetrics> {
        return combine(
            repository.protectionPreferences,
            repository.observeBlockedCountSince(startOfDayMillis),
            repository.totalBlockedCount,
            repository.enabledRulesCount,
            repository.allowedNumbersCount
        ) { prefs: ProtectionPreferences, blockedTodayCount, totalBlockedCount, activeRulesCount, allowedNumbersCount ->
            DashboardMetrics(
                blockUnknownEnabled = prefs.blockUnknownNumbers,
                allowRepeatedCallsEnabled = prefs.allowRepeatedCalls,
                blockInternationalEnabled = prefs.blockInternationalCalls,
                countryCallingCode = prefs.countryCallingCode,
                blockedTodayCount = blockedTodayCount,
                totalBlockedCount = totalBlockedCount,
                activeRulesCount = activeRulesCount,
                allowedNumbersCount = allowedNumbersCount
            )
        }
    }
}
