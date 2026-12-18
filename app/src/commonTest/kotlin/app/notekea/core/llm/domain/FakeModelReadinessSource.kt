package app.notekea.core.llm.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Whether the model can answer, as a test sets it in [readiness]: ready unless told otherwise. */
class FakeModelReadinessSource(
    initial: ModelReadiness = ModelReadiness.READY
) : ModelReadinessSource {
    val readiness = MutableStateFlow(value = initial)

    override fun observe(): Flow<ModelReadiness> = readiness
}
