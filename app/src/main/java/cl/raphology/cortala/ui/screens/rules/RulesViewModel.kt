package cl.raphology.cortala.ui.screens.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.AddRuleResult
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedRule
import cl.raphology.cortala.domain.usecase.ManageAllowedNumbersUseCase
import cl.raphology.cortala.domain.usecase.ManageRulesUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RulesTab {
    BLACKLIST,
    WHITELIST
}

data class RulesUiState(
    val rules: List<BlockedRule> = emptyList(),
    val allowedNumbers: List<AllowedNumber> = emptyList(),
    val selectedTab: RulesTab = RulesTab.BLACKLIST
)

sealed interface RulesEvent {
    data class Message(val text: String) : RulesEvent
    data class RuleDeleted(val rule: BlockedRule) : RulesEvent
    data class AllowedDeleted(val allowedNumber: AllowedNumber) : RulesEvent
}

class RulesViewModel(
    private val manageRulesUseCase: ManageRulesUseCase,
    private val manageAllowedNumbersUseCase: ManageAllowedNumbersUseCase
) : ViewModel() {

    private val selectedTab = MutableStateFlow(RulesTab.BLACKLIST)

    val uiState: StateFlow<RulesUiState> = combine(
        manageRulesUseCase.observeAll(),
        manageAllowedNumbersUseCase.observeAll(),
        selectedTab
    ) { rules, allowed, tab ->
        RulesUiState(
            rules = rules,
            allowedNumbers = allowed,
            selectedTab = tab
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RulesUiState()
    )

    private val _events = MutableSharedFlow<RulesEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<RulesEvent> = _events.asSharedFlow()

    fun selectTab(tab: RulesTab) {
        selectedTab.value = tab
    }

    fun addRule(prefixOrNumber: String, label: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (manageRulesUseCase.add(prefixOrNumber, label)) {
                AddRuleResult.Added -> {
                    onSuccess()
                    _events.emit(RulesEvent.Message("Regla agregada a Lista Negra"))
                }
                AddRuleResult.Duplicate -> {
                    _events.emit(RulesEvent.Message("Ese prefijo o número ya existe en Lista Negra"))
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

    fun addAllowedNumber(phoneNumber: String, label: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            when (manageAllowedNumbersUseCase.add(phoneNumber, label)) {
                AddRuleResult.Added -> {
                    onSuccess()
                    _events.emit(RulesEvent.Message("Número agregado a Lista Blanca"))
                }
                AddRuleResult.Duplicate -> {
                    _events.emit(RulesEvent.Message("Ese número ya está en Lista Blanca"))
                }
                AddRuleResult.Invalid -> {
                    _events.emit(RulesEvent.Message("Ingresa un número telefónico válido"))
                }
            }
        }
    }

    fun deleteAllowedNumber(allowedNumber: AllowedNumber) {
        viewModelScope.launch {
            manageAllowedNumbersUseCase.delete(allowedNumber)
            _events.emit(RulesEvent.AllowedDeleted(allowedNumber))
        }
    }

    fun restoreAllowedNumber(allowedNumber: AllowedNumber) {
        viewModelScope.launch {
            manageAllowedNumbersUseCase.restore(allowedNumber)
        }
    }

    companion object {
        fun provideFactory(
            manageRulesUseCase: ManageRulesUseCase,
            manageAllowedNumbersUseCase: ManageAllowedNumbersUseCase
        ): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    RulesViewModel(
                        manageRulesUseCase = manageRulesUseCase,
                        manageAllowedNumbersUseCase = manageAllowedNumbersUseCase
                    )
                }
            }
        }
    }
}
