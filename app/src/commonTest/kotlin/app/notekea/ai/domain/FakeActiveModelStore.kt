package app.notekea.ai.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** [ActiveModelStore] in memory, starting with [initial]; while [isRefusing], saving throws as a full disk does. */
class FakeActiveModelStore(initial: ModelSize? = null) : ActiveModelStore {
    val kept = MutableStateFlow(value = initial)
    var isRefusing = false

    override fun observe(): Flow<ModelSize?> = kept

    override suspend fun save(size: ModelSize?) {
        check(value = !isRefusing) { "The settings could not be written" }
        kept.value = size
    }
}
