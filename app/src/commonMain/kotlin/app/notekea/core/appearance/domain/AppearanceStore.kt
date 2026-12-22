package app.notekea.core.appearance.domain

import kotlinx.coroutines.flow.Flow

/** Kept the same for every vault and every window. */
interface AppearanceStore {
    /** The kept appearance, then each [update], so every window follows a change at once. */
    fun observe(): Flow<Appearance>

    /** Applies [change] to the appearance kept at the time, so a change made elsewhere is never written over. */
    suspend fun update(change: (Appearance) -> Appearance)
}
