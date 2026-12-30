package app.notekea.core.notes.domain.properties

import app.notekea.core.notes.domain.Gate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePropertyPreferencesStore(
    preferences: PropertyPreferences = PropertyPreferences()
) : PropertyPreferencesStore {
    val kept = MutableStateFlow(preferences)
    val gate = Gate()

    override fun observe(): Flow<PropertyPreferences> = kept

    override suspend fun update(change: (PropertyPreferences) -> PropertyPreferences) {
        gate.pass()
        kept.value = change(kept.value)
    }
}
