package cl.raphology.cortala.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cortala_po_preferences"
)

/**
 * Repositorio basado en Jetpack DataStore Preferences para preferencias simples de bloqueo.
 */
class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val BLOCK_UNKNOWN_NUMBERS = booleanPreferencesKey("block_unknown_numbers")
    }

    val blockUnknownNumbers: Flow<Boolean> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[Keys.BLOCK_UNKNOWN_NUMBERS] ?: false
        }

    suspend fun isBlockUnknownEnabled(): Boolean {
        return blockUnknownNumbers.first()
    }

    suspend fun setBlockUnknownEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[Keys.BLOCK_UNKNOWN_NUMBERS] = enabled
        }
    }
}
