package cl.raphology.cortala.di

import android.content.Context
import cl.raphology.cortala.data.backup.JsonBackupSerializer
import cl.raphology.cortala.data.device.AndroidDeviceInfoRepository
import cl.raphology.cortala.data.local.AppDatabase
import cl.raphology.cortala.data.preferences.UserPreferencesRepository
import cl.raphology.cortala.data.repository.DefaultCallBlockerRepository
import cl.raphology.cortala.domain.repository.BackupSerializer
import cl.raphology.cortala.domain.repository.CallBlockerRepository
import cl.raphology.cortala.domain.repository.DeviceInfoRepository
import cl.raphology.cortala.domain.usecase.BackupRestoreUseCase
import cl.raphology.cortala.domain.usecase.EvaluateIncomingCallUseCase
import cl.raphology.cortala.domain.usecase.GetDeviceInfoUseCase
import cl.raphology.cortala.domain.usecase.ManageAllowedNumbersUseCase
import cl.raphology.cortala.domain.usecase.ManageHistoryUseCase
import cl.raphology.cortala.domain.usecase.ManageRulesUseCase
import cl.raphology.cortala.domain.usecase.ObserveDashboardMetricsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Contenedor de dependencias de la aplicación (DI manual ligero sin fricción de reflexión).
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val callBlockerRepository: CallBlockerRepository by lazy {
        DefaultCallBlockerRepository(
            ruleDao = database.blockedRuleDao(),
            allowedDao = database.allowedNumberDao(),
            logDao = database.blockedCallLogDao(),
            preferencesRepository = preferencesRepository
        )
    }

    val deviceInfoRepository: DeviceInfoRepository by lazy {
        AndroidDeviceInfoRepository(appContext)
    }

    val backupSerializer: BackupSerializer by lazy {
        JsonBackupSerializer()
    }

    val observeDashboardMetricsUseCase: ObserveDashboardMetricsUseCase by lazy {
        ObserveDashboardMetricsUseCase(callBlockerRepository)
    }

    val manageRulesUseCase: ManageRulesUseCase by lazy {
        ManageRulesUseCase(callBlockerRepository)
    }

    val manageAllowedNumbersUseCase: ManageAllowedNumbersUseCase by lazy {
        ManageAllowedNumbersUseCase(callBlockerRepository)
    }

    val manageHistoryUseCase: ManageHistoryUseCase by lazy {
        ManageHistoryUseCase(callBlockerRepository)
    }

    val getDeviceInfoUseCase: GetDeviceInfoUseCase by lazy {
        GetDeviceInfoUseCase(deviceInfoRepository)
    }

    val evaluateIncomingCallUseCase: EvaluateIncomingCallUseCase by lazy {
        EvaluateIncomingCallUseCase(callBlockerRepository)
    }

    val backupRestoreUseCase: BackupRestoreUseCase by lazy {
        BackupRestoreUseCase(
            repository = callBlockerRepository,
            serializer = backupSerializer
        )
    }
}
