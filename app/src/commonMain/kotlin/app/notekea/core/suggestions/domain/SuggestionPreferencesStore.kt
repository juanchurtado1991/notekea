package app.notekea.core.suggestions.domain

import kotlinx.coroutines.flow.Flow

/** Where [SuggestionPreferences] are kept: every window sees an [update] at once. */
interface SuggestionPreferencesStore {
    fun observe(): Flow<SuggestionPreferences>

    /** The preferences [change]d from those kept at the time, so changes from two windows both stay. */
    suspend fun update(change: (SuggestionPreferences) -> SuggestionPreferences)
}
