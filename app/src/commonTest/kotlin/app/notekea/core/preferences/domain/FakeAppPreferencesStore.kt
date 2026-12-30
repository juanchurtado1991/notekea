package app.notekea.core.preferences.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAppPreferencesStore(initial: AppPreferences = AppPreferences()) : AppPreferencesStore {
    private val current = MutableStateFlow(initial)

    val saved: AppPreferences get() = current.value

    override fun observe(): Flow<AppPreferences> = current

    override suspend fun update(change: (AppPreferences) -> AppPreferences) = current.update(change)
}
