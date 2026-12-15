package cl.raphology.cortala.ui.screens.home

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
import cl.raphology.cortala.domain.usecase.DashboardMetrics
import cl.raphology.cortala.domain.usecase.GetDeviceInfoUseCase
import cl.raphology.cortala.domain.usecase.ObserveDashboardMetricsUseCase
import cl.raphology.cortala.util.PermissionHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val requirementsStatus: ServiceRequirementsStatus = ServiceRequirementsStatus(
        isRoleAvailable = true,
        isCallScreeningRoleHeld = false,
        hasReadContacts = false,
        hasReadPhoneState = false,
        hasReadCallLog = false
    ),
    val deviceInfo: DeviceInfo? = null,
    val blockUnknownEnabled: Boolean = false,
    val allowRepeatedCallsEnabled: Boolean = false,
    val blockInternationalEnabled: Boolean = false,
    val countryCallingCode: String = ProtectionPreferences.DEFAULT_COUNTRY_CODE,
    val blockedTodayCount: Int = 0,
    val totalBlockedCount: Int = 0,
    val activeRulesCount: Int = 0,
    val allowedNumbersCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val observeDashboardMetricsUseCase: ObserveDashboardMetricsUseCase,
    private val callBlockerRepository: CallBlockerRepository,
    private val getDeviceInfoUseCase: GetDeviceInfoUseCase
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
    private val startOfDayMillis = MutableStateFlow(currentStartOfDayMillis())

    private val metricsFlow = startOfDayMillis.flatMapLatest { startMillis ->
        observeDashboardMetricsUseCase(startMillis)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        requirementsStatus,
        deviceInfo,
        metricsFlow
    ) { status, info, metrics: DashboardMetrics ->
        HomeUiState(
            requirementsStatus = status,
            deviceInfo = info,
            blockUnknownEnabled = metrics.blockUnknownEnabled,
            allowRepeatedCallsEnabled = metrics.allowRepeatedCallsEnabled,
            blockInternationalEnabled = metrics.blockInternationalEnabled,
            countryCallingCode = metrics.countryCallingCode,
            blockedTodayCount = metrics.blockedTodayCount,
            totalBlockedCount = metrics.totalBlockedCount,
            activeRulesCount = metrics.activeRulesCount,
            allowedNumbersCount = metrics.allowedNumbersCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    init {
        loadDeviceInfo()
    }

    fun refreshSystemStatus(context: Context) {
        requirementsStatus.value = PermissionHelper.inspectStatus(context)
        startOfDayMillis.value = currentStartOfDayMillis()
        loadDeviceInfo()
    }

    fun setBlockUnknownEnabled(enabled: Boolean) {
        viewModelScope.launch {
            callBlockerRepository.setBlockUnknownEnabled(enabled)
        }
    }

    fun setAllowRepeatedCallsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            callBlockerRepository.setAllowRepeatedCallsEnabled(enabled)
        }
    }

    private fun loadDeviceInfo() {
        viewModelScope.launch {
            deviceInfo.value = runCatching { getDeviceInfoUseCase() }.getOrNull()
        }
    }

    private fun currentStartOfDayMillis(): Long {
        return LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    companion object {
        fun provideFactory(
            observeDashboardMetricsUseCase: ObserveDashboardMetricsUseCase,
            callBlockerRepository: CallBlockerRepository,
            getDeviceInfoUseCase: GetDeviceInfoUseCase
        ): ViewModelProvider.Factory {
            return viewModelFactory {
                initializer {
                    HomeViewModel(
                        observeDashboardMetricsUseCase = observeDashboardMetricsUseCase,
                        callBlockerRepository = callBlockerRepository,
                        getDeviceInfoUseCase = getDeviceInfoUseCase
                    )
                }
            }
        }
    }
}
