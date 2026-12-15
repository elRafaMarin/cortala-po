package cl.raphology.cortala.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.DeviceInfo
import cl.raphology.cortala.domain.model.ProtectionPreferences
import cl.raphology.cortala.domain.model.ServiceRequirementsStatus
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import cl.raphology.cortala.domain.usecase.BackupRestoreUseCase
import cl.raphology.cortala.domain.usecase.GetDeviceInfoUseCase
import cl.raphology.cortala.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val requirementsStatus: ServiceRequirementsStatus = ServiceRequirementsStatus(
        isRoleAvailable = true,
        isCallScreeningRoleHeld = false,
        hasReadContacts = false,
        hasReadPhoneState = false,
        hasReadCallLog = false
    ),
    val deviceInfo: DeviceInfo? = null,
    val preferences: ProtectionPreferences = ProtectionPreferences()
)

class SettingsViewModel(
    private val getDeviceInfoUseCase: GetDeviceInfoUseCase,
    private val callBlockerRepository: CallBlockerRepository,
    private val backupRestoreUseCase: BackupRestoreUseCase
) : ViewModel() {

    private val requirementsStatus = MutableStateFlow(
        ServiceRequirementsStatus(
            isRoleAvailable = true,
            isCallScreeningRoleHeld = false,
            hasReadContacts = false,
            hasReadPhoneState = false,
            hasReadCallLog = false
        )
    )
    private val deviceInfo = MutableStateFlow<DeviceInfo?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        requirementsStatus,
        deviceInfo,
        callBlockerRepository.protectionPreferences
    ) { status, info, prefs ->
        SettingsUiState(
            requirementsStatus = status,
            deviceInfo = info,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        loadDeviceInfo()
    }

    fun refresh(context: Context) {
        requirementsStatus.value = PermissionHelper.inspectStatus(context)
        loadDeviceInfo()
    }

    fun setCountryCallingCode(code: String) {
        viewModelScope.launch {
            callBlockerRepository.setCountryCallingCode(code)
            _messages.emit("País base actualizado a $code")
        }
    }

    fun setBlockInternationalEnabled(enabled: Boolean) {
        viewModelScope.launch {
            callBlockerRepository.setBlockInternationalCallsEnabled(enabled)
        }
    }

    fun exportBackupToAction(writeJson: suspend (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    backupRestoreUseCase.exportJson()
                }
                withContext(Dispatchers.IO) {
                    writeJson(json)
                }
            }.onSuccess {
                _messages.emit("Respaldo JSON exportado correctamente")
            }.onFailure {
                _messages.emit("No se pudo exportar el respaldo JSON")
            }
        }
    }

    fun importBackupFromAction(readJson: suspend () -> String) {
        viewModelScope.launch {
            runCatching {
                val rawJson = withContext(Dispatchers.IO) { readJson() }
                withContext(Dispatchers.IO) {
                    backupRestoreUseCase.importJson(rawJson)
                }
            }.onSuccess { result ->
                val summary = "Respaldo restaurado: +${result.addedRules} regla(s), +${result.addedAllowedNumbers} permitida(s)"
                _messages.emit(summary)
            }.onFailure {
                _messages.emit("El archivo JSON de respaldo no es válido")
            }
        }
    }

    private fun loadDeviceInfo() {
        viewModelScope.launch {
            val info = runCatching { getDeviceInfoUseCase() }.getOrNull()
            if (info != null) {
                deviceInfo.value = info
            }
        }
    }

    companion object {
        fun provideFactory(
            getDeviceInfoUseCase: GetDeviceInfoUseCase,
            callBlockerRepository: CallBlockerRepository,
            backupRestoreUseCase: BackupRestoreUseCase
        ): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    SettingsViewModel(
                        getDeviceInfoUseCase = getDeviceInfoUseCase,
                        callBlockerRepository = callBlockerRepository,
                        backupRestoreUseCase = backupRestoreUseCase
                    )
                }
            }
        }
    }
}
