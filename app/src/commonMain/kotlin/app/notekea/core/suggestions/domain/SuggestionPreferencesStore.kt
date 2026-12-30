package app.notekea.core.suggestions.domain

import kotlinx.coroutines.flow.Flow

interface SuggestionPreferencesStore {
    fun observe(): Flow<SuggestionPreferences>

    suspend fun update(change: (SuggestionPreferences) -> SuggestionPreferences)
}
