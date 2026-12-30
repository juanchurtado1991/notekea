package app.notekea.feature.ai.domain

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.LlmError

fun interface ModelSetupSource {
    suspend fun current(): Outcome<ModelSetup, LlmError>
}
