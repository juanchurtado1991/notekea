package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow

/** Where [PropertyPreferences] are kept: every window sees an [update] at once. */
interface PropertyPreferencesStore {
    fun observe(): Flow<PropertyPreferences>

    /** The preferences [change]d from those kept at the time, so changes from two windows both stay. */
    suspend fun update(change: (PropertyPreferences) -> PropertyPreferences)
}
