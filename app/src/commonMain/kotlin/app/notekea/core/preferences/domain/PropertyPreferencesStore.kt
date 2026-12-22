package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow

/** Every window sees an [update] at once. */
interface PropertyPreferencesStore {
    fun observe(): Flow<PropertyPreferences>

    /** Applies [change] to the preferences kept at the time, so changes from two windows both stay. */
    suspend fun update(change: (PropertyPreferences) -> PropertyPreferences)
}
