package cl.raphology.cortala.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.usecase.ManageAllowedNumbersUseCase
import cl.raphology.cortala.domain.usecase.ManageHistoryUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

enum class HistoryFilter {
    ALL,
    TODAY
}

data class HistoryUiState(
    val logs: List<BlockedCallLog> = emptyList(),
    val selectedFilter: HistoryFilter = HistoryFilter.ALL,
    val todayCount: Int = 0,
    val totalCount: Int = 0
)

class HistoryViewModel(
    private val manageHistoryUseCase: ManageHistoryUseCase,
    private val manageAllowedNumbersUseCase: ManageAllowedNumbersUseCase,
    private val startOfDayMillisProvider: () -> Long = { defaultStartOfDayMillis() }
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(HistoryFilter.ALL)
    private val startOfDayMillis = MutableStateFlow(startOfDayMillisProvider())

    val uiState: StateFlow<HistoryUiState> = combine(
        manageHistoryUseCase.observeAll(),
        selectedFilter,
        startOfDayMillis
    ) { allLogs, filter, dayStart ->
        val todayLogs = allLogs.filter { it.timestamp >= dayStart }
        val visibleLogs = when (filter) {
            HistoryFilter.ALL -> allLogs
            HistoryFilter.TODAY -> todayLogs
        }
        HistoryUiState(
            logs = visibleLogs,
            selectedFilter = filter,
            todayCount = todayLogs.size,
            totalCount = allLogs.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState()
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun selectFilter(filter: HistoryFilter) {
        startOfDayMillis.value = startOfDayMillisProvider()
        selectedFilter.value = filter
    }

    fun refreshDateBoundary() {
        startOfDayMillis.value = startOfDayMillisProvider()
    }

    fun allowNumberFromHistory(log: BlockedCallLog) {
        viewModelScope.launch {
            when (manageAllowedNumbersUseCase.add(log.phoneNumber, "Permitido desde historial")) {
                AddRuleResult.Added -> _messages.emit("${log.phoneNumber} agregado a Lista Blanca")
                AddRuleResult.Duplicate -> _messages.emit("${log.phoneNumber} ya está en Lista Blanca")
                AddRuleResult.Invalid -> _messages.emit("No se puede agregar un número privado u oculto")
            }
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            manageHistoryUseCase.clearAll()
        }
    }

    companion object {
        private fun defaultStartOfDayMillis(): Long {
            return LocalDate.now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }

        fun provideFactory(
            manageHistoryUseCase: ManageHistoryUseCase,
            manageAllowedNumbersUseCase: ManageAllowedNumbersUseCase
        ): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    HistoryViewModel(
                        manageHistoryUseCase = manageHistoryUseCase,
                        manageAllowedNumbersUseCase = manageAllowedNumbersUseCase
                    )
                }
            }
        }
    }
}
