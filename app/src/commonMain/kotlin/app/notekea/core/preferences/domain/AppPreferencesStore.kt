package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow

/** App-wide, not per vault: read once, then every change seen at once. */
interface AppPreferencesStore {
    fun observe(): Flow<AppPreferences>

    /** Applies [change] to the preferences kept at the time, so a change made elsewhere is never written over. */
    suspend fun update(change: (AppPreferences) -> AppPreferences)
}
