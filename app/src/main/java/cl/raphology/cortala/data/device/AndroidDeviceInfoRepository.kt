package cl.raphology.cortala.data.device

import android.content.Context
import cl.raphology.cortala.domain.model.DeviceInfo
import cl.raphology.cortala.domain.repository.DeviceInfoRepository
import cl.raphology.cortala.util.DeviceInfoProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Implementación Android de [DeviceInfoRepository] que recopila los datos en [Dispatchers.IO].
 */
class AndroidDeviceInfoRepository(
    context: Context
) : DeviceInfoRepository {

    private val appContext = context.applicationContext

    override suspend fun getDeviceInfo(): DeviceInfo = withContext(Dispatchers.IO) {
        DeviceInfoProvider.collect(appContext)
    }
}
