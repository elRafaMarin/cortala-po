package cl.raphology.cortala.ui.screens.permissions

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.raphology.cortala.domain.model.ServiceRequirementsStatus
import cl.raphology.cortala.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PermissionsUiState(
    val requirementsStatus: ServiceRequirementsStatus = ServiceRequirementsStatus(
        isRoleAvailable = true,
        isCallScreeningRoleHeld = false,
        hasReadContacts = false,
        hasReadPhoneState = false,
        hasReadCallLog = false
    )
)

class PermissionsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PermissionsUiState())
    val uiState: StateFlow<PermissionsUiState> = _uiState.asStateFlow()

    fun refreshStatus(context: Context) {
        _uiState.value = PermissionsUiState(
            requirementsStatus = PermissionHelper.inspectStatus(context)
        )
    }

    companion object {
        fun provideFactory(): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    PermissionsViewModel()
                }
            }
        }
    }
}
