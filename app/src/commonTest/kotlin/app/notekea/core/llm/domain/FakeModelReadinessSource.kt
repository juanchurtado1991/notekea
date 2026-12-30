package app.notekea.core.llm.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeModelReadinessSource(initial: ModelReadiness = ModelReadiness.READY) : ModelReadinessSource {
    val readiness = MutableStateFlow(initial)

    override fun observe(): Flow<ModelReadiness> = readiness
}
