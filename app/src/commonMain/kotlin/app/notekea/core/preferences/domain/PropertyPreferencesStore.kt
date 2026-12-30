package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow

interface PropertyPreferencesStore {
    fun observe(): Flow<PropertyPreferences>

    suspend fun update(change: (PropertyPreferences) -> PropertyPreferences)
}
