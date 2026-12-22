package app.notekea.core.appearance.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** [observe] gives the [kept] appearance and then each one saved, as the real store does. */
class FakeAppearanceStore(initial: Appearance = Appearance()) : AppearanceStore {
    private val current = MutableStateFlow(initial)

    /** Thrown by every update when set. */
    var failure: Throwable? = null

    val kept: Appearance get() = current.value

    override fun observe(): Flow<Appearance> = current

    override suspend fun update(change: (Appearance) -> Appearance) {
        failure?.let {
            throw it
        }

        current.update(change)
    }
}
