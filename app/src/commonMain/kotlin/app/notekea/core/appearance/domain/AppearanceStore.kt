package app.notekea.core.appearance.domain

import kotlinx.coroutines.flow.Flow

interface AppearanceStore {
    fun observe(): Flow<Appearance>

    /** Applies [change] to the currently kept appearance, so changes made elsewhere are never overwritten. */
    suspend fun update(change: (Appearance) -> Appearance)
}
