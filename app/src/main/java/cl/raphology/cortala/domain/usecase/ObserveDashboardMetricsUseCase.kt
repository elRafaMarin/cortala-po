package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DashboardMetrics(
    val blockUnknownEnabled: Boolean,
    val blockedTodayCount: Int,
    val totalBlockedCount: Int,
    val activeRulesCount: Int
)

/**
 * Observa en tiempo real las métricas principales mostradas en el tablero inicial.
 */
class ObserveDashboardMetricsUseCase(
    private val repository: CallBlockerRepository
) {
    operator fun invoke(startOfDayMillis: Long): Flow<DashboardMetrics> {
        return combine(
            repository.blockUnknownNumbers,
            repository.observeBlockedCountSince(startOfDayMillis),
            repository.totalBlockedCount,
            repository.enabledRulesCount
        ) { blockUnknownEnabled, blockedTodayCount, totalBlockedCount, activeRulesCount ->
            DashboardMetrics(
                blockUnknownEnabled = blockUnknownEnabled,
                blockedTodayCount = blockedTodayCount,
                totalBlockedCount = totalBlockedCount,
                activeRulesCount = activeRulesCount
            )
        }
    }
}
