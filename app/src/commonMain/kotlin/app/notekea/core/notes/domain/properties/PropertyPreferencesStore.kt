package app.notekea.core.notes.domain.properties

import kotlinx.coroutines.flow.Flow

interface PropertyPreferencesStore {
    fun observe(): Flow<PropertyPreferences>

    suspend fun update(change: (PropertyPreferences) -> PropertyPreferences)
}
