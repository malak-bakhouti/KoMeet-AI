package fr.unica.miage.komeet.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fr.unica.miage.komeet.data.remote.dto.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "komeet_session")

@Serializable
data class SearchFilters(
    val userId: String = "",
    val gender: String = "",
    val city: String = "",
    val department: String = "",
    val revision: Long = 0
)

class SessionDataStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_USER_DATA = stringPreferencesKey("user_data")
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_ACCESS_TOKEN]
    }

    val currentUserFlow: Flow<UserDto?> = context.dataStore.data.map { preferences ->
        preferences[KEY_USER_DATA]?.let { userJson ->
            try {
                json.decodeFromString<UserDto>(userJson)
            } catch (e: Exception) {
                null
            }
        }
    }

    // Le serveur ne stocke que minAge, maxAge et country.
    // Les critères complémentaires sont isolés par compte dans DataStore.
    val searchFiltersFlow: Flow<SearchFilters> = context.dataStore.data.map { prefs ->
        val user = prefs[KEY_USER_DATA]?.let {
            runCatching { json.decodeFromString<UserDto>(it) }.getOrNull()
        }
        val id = user?.id.orEmpty()
        val key = stringPreferencesKey("search_filters_$id")
        prefs[key]?.let {
            runCatching { json.decodeFromString<SearchFilters>(it) }.getOrNull()
        } ?: SearchFilters(userId = id)
    }

    suspend fun saveSearchFilters(gender: String, city: String, department: String) {
        context.dataStore.edit { prefs ->
            val user = prefs[KEY_USER_DATA]?.let { json.decodeFromString<UserDto>(it) }
                ?: error("Veuillez vous reconnecter.")
            val key = stringPreferencesKey("search_filters_${user.id}")
            val previous = prefs[key]?.let {
                runCatching { json.decodeFromString<SearchFilters>(it) }.getOrNull()
            }
            prefs[key] = json.encodeToString(SearchFilters(
                userId = user.id,
                gender = gender,
                city = city.trim(),
                department = department.trim(),
                revision = (previous?.revision ?: 0) + 1
            ))
        }
    }

    suspend fun saveSession(token: String, user: UserDto) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ACCESS_TOKEN] = token
            preferences[KEY_USER_DATA] = json.encodeToString(user)
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_ACCESS_TOKEN)
            preferences.remove(KEY_USER_DATA)
        }
    }

    suspend fun getAccessToken(): String? {
        return accessTokenFlow.firstOrNull()
    }
}
