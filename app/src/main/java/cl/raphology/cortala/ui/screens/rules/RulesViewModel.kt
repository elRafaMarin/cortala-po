package cl.raphology.cortala.ui.screens.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.usecase.ManageRulesUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RulesUiState(
    val rules: List<BlockedRule> = emptyList()
)

sealed interface RulesEvent {
    data class Message(val text: String) : RulesEvent
    data class RuleDeleted(val rule: BlockedRule) : RulesEvent
}

class RulesViewModel(
    private val manageRulesUseCase: ManageRulesUseCase
) : ViewModel() {

    val uiState: StateFlow<RulesUiState> = manageRulesUseCase.observeAll()
        .map { RulesUiState(rules = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = RulesUiState()
        )

    private val _events = MutableSharedFlow<RulesEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<RulesEvent> = _events.asSharedFlow()

    fun addRule(prefixOrNumber: String, label: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (manageRulesUseCase.add(prefixOrNumber, label)) {
                AddRuleResult.Added -> {
                    onSuccess()
                    _events.emit(RulesEvent.Message("Regla agregada correctamente"))
                }
                AddRuleResult.Duplicate -> {
                    _events.emit(RulesEvent.Message("Ese prefijo o número ya existe en la lista"))
                }
                AddRuleResult.Invalid -> {
                    _events.emit(RulesEvent.Message("Ingresa un prefijo o número válido (solo dígitos y + opcional)"))
                }
            }
        }
    }

    fun importBulkRules(rawText: String, label: String, onCompleted: () -> Unit = {}) {
        viewModelScope.launch {
            val result = manageRulesUseCase.importBulk(rawText, label)
            if (result.insertedCount == 0 && result.duplicateCount == 0) {
                _events.emit(RulesEvent.Message("No se encontraron números o prefijos válidos para importar"))
                return@launch
            }
            onCompleted()
            val summary = buildString {
                append("Importadas ${result.insertedCount} regla(s)")
                if (result.duplicateCount > 0) append(" · ${result.duplicateCount} duplicada(s)")
                if (result.invalidCount > 0) append(" · ${result.invalidCount} inválida(s)")
            }
            _events.emit(RulesEvent.Message(summary))
        }
    }

    fun toggleRule(ruleId: Int, isEnabled: Boolean) {
        viewModelScope.launch {
            manageRulesUseCase.setEnabled(ruleId, isEnabled)
        }
    }

    fun deleteRule(rule: BlockedRule) {
        viewModelScope.launch {
            manageRulesUseCase.delete(rule)
            _events.emit(RulesEvent.RuleDeleted(rule))
        }
    }

    fun restoreRule(rule: BlockedRule) {
        viewModelScope.launch {
            manageRulesUseCase.restore(rule)
        }
    }

    companion object {
        fun provideFactory(manageRulesUseCase: ManageRulesUseCase): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    RulesViewModel(manageRulesUseCase)
                }
            }
        }
    }
}
