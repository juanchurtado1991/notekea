package app.notekea.ai.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmError

fun interface ModelSetupSource {
    suspend fun current(): Outcome<ModelSetup, LlmError>
}
