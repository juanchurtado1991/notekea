package app.notekea.core.suggestions.domain

import kotlinx.coroutines.flow.Flow

/** Where [SuggestionPreferences] are kept: every window sees a [save] at once. */
interface SuggestionPreferencesStore {
    fun observe(): Flow<SuggestionPreferences>

    suspend fun save(preferences: SuggestionPreferences)
}
