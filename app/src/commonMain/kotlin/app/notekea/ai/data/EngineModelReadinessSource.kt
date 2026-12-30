package app.notekea.ai.data

import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.ModelInstaller
import app.notekea.ai.domain.modelChangesOf
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.llm.domain.ModelReadinessSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

class EngineModelReadinessSource(
    private val llmEngine: LlmEngine,
    private val models: ActiveModelStore,
    private val installer: ModelInstaller
) : ModelReadinessSource {
    override fun observe(): Flow<ModelReadiness> = merge(flowOf(Unit), modelChangesOf(models, installer)).map {
        when (val ready = llmEngine.readiness()) {
            is Outcome.Success -> ModelReadiness.READY
            is Outcome.Failure -> ModelReadiness.of(ready.error)
        }
    }
}
