package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow

interface AppPreferencesStore {
    fun observe(): Flow<AppPreferences>

    suspend fun update(change: (AppPreferences) -> AppPreferences)
}
