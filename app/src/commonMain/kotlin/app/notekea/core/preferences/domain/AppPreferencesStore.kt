package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow

/** App-wide, not per vault: read once, then every change seen at once. */
interface AppPreferencesStore {
    fun observe(): Flow<AppPreferences>

    suspend fun save(preferences: AppPreferences)
}
