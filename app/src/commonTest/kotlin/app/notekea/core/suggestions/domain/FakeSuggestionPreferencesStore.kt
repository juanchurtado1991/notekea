package app.notekea.core.suggestions.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** [SuggestionPreferencesStore] in memory: [saved] holds what was saved last, which every observer sees. */
class FakeSuggestionPreferencesStore(
    initial: SuggestionPreferences = SuggestionPreferences()
) : SuggestionPreferencesStore {
    val saved = MutableStateFlow(value = initial)

    override fun observe(): Flow<SuggestionPreferences> = saved

    override suspend fun save(preferences: SuggestionPreferences) {
        saved.value = preferences
    }
}
