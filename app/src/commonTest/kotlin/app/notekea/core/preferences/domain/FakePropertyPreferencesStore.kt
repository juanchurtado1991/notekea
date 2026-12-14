package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** [PropertyPreferencesStore] in memory, starting with [preferences]. */
class FakePropertyPreferencesStore(
    preferences: PropertyPreferences = PropertyPreferences()
) : PropertyPreferencesStore {
    val kept = MutableStateFlow(value = preferences)

    override fun observe(): Flow<PropertyPreferences> = kept

    override suspend fun update(change: (PropertyPreferences) -> PropertyPreferences) {
        kept.value = change(kept.value)
    }
}
