package cl.raphology.cortala.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.usecase.ManageHistoryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val logs: List<BlockedCallLog> = emptyList()
)

class HistoryViewModel(
    private val manageHistoryUseCase: ManageHistoryUseCase
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = manageHistoryUseCase.observeAll()
        .map { HistoryUiState(logs = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState()
        )

    fun clearAllLogs() {
        viewModelScope.launch {
            manageHistoryUseCase.clearAll()
        }
    }

    companion object {
        fun provideFactory(manageHistoryUseCase: ManageHistoryUseCase): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    HistoryViewModel(manageHistoryUseCase)
                }
            }
        }
    }
}
