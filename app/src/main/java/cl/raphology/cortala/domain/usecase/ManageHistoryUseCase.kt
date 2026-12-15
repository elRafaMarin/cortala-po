package cl.raphology.cortala.domain.usecase

import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import kotlinx.coroutines.flow.Flow

/**
 * Caso de uso para consultar y limpiar el historial de llamadas bloqueadas.
 */
class ManageHistoryUseCase(
    private val repository: CallBlockerRepository
) {
    fun observeAll(): Flow<List<BlockedCallLog>> = repository.allLogs

    suspend fun clearAll() {
        repository.clearAllLogs()
    }
}
