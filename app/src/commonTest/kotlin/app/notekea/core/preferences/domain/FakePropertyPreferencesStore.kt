package app.notekea.core.preferences.domain

import app.notekea.core.notes.domain.Gate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** The properties' settings in memory; an update goes through [gate], as the disk takes its time. */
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
