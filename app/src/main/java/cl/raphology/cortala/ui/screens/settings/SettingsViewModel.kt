package cl.raphology.cortala.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.DeviceInfo
import cl.raphology.cortala.domain.model.ServiceRequirementsStatus
import cl.raphology.cortala.domain.usecase.GetDeviceInfoUseCase
import cl.raphology.cortala.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val requirementsStatus: ServiceRequirementsStatus = ServiceRequirementsStatus(
        isRoleAvailable = true,
        isCallScreeningRoleHeld = false,
        hasReadContacts = false,
        hasReadPhoneState = false,
        hasReadCallLog = false
    ),
    val deviceInfo: DeviceInfo? = null
)

class SettingsViewModel(
    private val getDeviceInfoUseCase: GetDeviceInfoUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadDeviceInfo()
    }

    fun refresh(context: Context) {
        val status = PermissionHelper.inspectStatus(context)
        _uiState.update { it.copy(requirementsStatus = status) }
        loadDeviceInfo()
    }

    private fun loadDeviceInfo() {
        viewModelScope.launch {
            val info = runCatching { getDeviceInfoUseCase() }.getOrNull()
            if (info != null) {
                _uiState.update { it.copy(deviceInfo = info) }
            }
        }
    }

    companion object {
        fun provideFactory(getDeviceInfoUseCase: GetDeviceInfoUseCase): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    SettingsViewModel(getDeviceInfoUseCase)
                }
            }
        }
    }
}
