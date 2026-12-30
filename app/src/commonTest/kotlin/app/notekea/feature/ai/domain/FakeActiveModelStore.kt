package app.notekea.feature.ai.domain

import app.notekea.core.llm.domain.ModelSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeActiveModelStore(initial: ModelSize? = null) : ActiveModelStore {
    val kept = MutableStateFlow(initial)
    var isRefusing = false

    override fun observe(): Flow<ModelSize?> = kept

    override suspend fun save(size: ModelSize?) {
        check(!isRefusing) { "The settings could not be written" }
        kept.value = size
    }
}
