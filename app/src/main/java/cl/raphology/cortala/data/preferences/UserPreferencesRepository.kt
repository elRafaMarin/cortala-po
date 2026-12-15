package cl.raphology.cortala.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.raphology.cortala.domain.PhoneNumberNormalizer
import cl.raphology.cortala.domain.model.ProtectionPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cortala_po_preferences"
)

/**
 * Repositorio basado en Jetpack DataStore Preferences para preferencias de bloqueo y país base.
 */
class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val BLOCK_UNKNOWN_NUMBERS = booleanPreferencesKey("block_unknown_numbers")
        val ALLOW_REPEATED_CALLS = booleanPreferencesKey("allow_repeated_calls")
        val BLOCK_INTERNATIONAL_CALLS = booleanPreferencesKey("block_international_calls")
        val COUNTRY_CALLING_CODE = stringPreferencesKey("country_calling_code")
    }

    val protectionPreferences: Flow<ProtectionPreferences> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            ProtectionPreferences(
                blockUnknownNumbers = preferences[Keys.BLOCK_UNKNOWN_NUMBERS] ?: false,
                allowRepeatedCalls = preferences[Keys.ALLOW_REPEATED_CALLS] ?: false,
                blockInternationalCalls = preferences[Keys.BLOCK_INTERNATIONAL_CALLS] ?: false,
                countryCallingCode = PhoneNumberNormalizer.normalizeCountryCode(
                    preferences[Keys.COUNTRY_CALLING_CODE] ?: ProtectionPreferences.DEFAULT_COUNTRY_CODE
                )
            )
        }

    val blockUnknownNumbers: Flow<Boolean> = protectionPreferences.map { it.blockUnknownNumbers }

    suspend fun getProtectionPreferences(): ProtectionPreferences {
        return protectionPreferences.first()
    }

    suspend fun isBlockUnknownEnabled(): Boolean {
        return getProtectionPreferences().blockUnknownNumbers
    }

    suspend fun setBlockUnknownEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.BLOCK_UNKNOWN_NUMBERS] = enabled
        }
    }

    suspend fun setAllowRepeatedCallsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.ALLOW_REPEATED_CALLS] = enabled
        }
    }

    suspend fun setBlockInternationalCallsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.BLOCK_INTERNATIONAL_CALLS] = enabled
        }
    }

    suspend fun setCountryCallingCode(rawCode: String) {
        val normalized = PhoneNumberNormalizer.normalizeCountryCode(rawCode)
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.COUNTRY_CALLING_CODE] = normalized
        }
    }

    suspend fun updateProtectionPreferences(updated: ProtectionPreferences) {
        val normalized = PhoneNumberNormalizer.normalizeCountryCode(updated.countryCallingCode)
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.BLOCK_UNKNOWN_NUMBERS] = updated.blockUnknownNumbers
            preferences[Keys.ALLOW_REPEATED_CALLS] = updated.allowRepeatedCalls
            preferences[Keys.BLOCK_INTERNATIONAL_CALLS] = updated.blockInternationalCalls
            preferences[Keys.COUNTRY_CALLING_CODE] = normalized
        }
    }
}
