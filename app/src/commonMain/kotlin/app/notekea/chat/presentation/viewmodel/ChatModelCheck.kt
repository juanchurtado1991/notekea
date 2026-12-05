package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.chat.presentation.model.ModelStatus
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError

/** Whether the chat's model is there and fits this computer: asked when the chat starts or the model changes. */
internal class ChatModelCheck(
    private val llmEngine: LlmEngine,
    private val host: ChatHost
) {
    suspend fun check() {
        val status = when (val ready = llmEngine.readiness()) {
            is Outcome.Success -> {
                val info = ready.value
                host.reduce { it.copy(isSmall = info.isSmall, tier = info.tier) }
                ModelStatus.READY
            }

            is Outcome.Failure -> {
                statusOf(error = ready.error)
            }
        }

        host.reduce { it.copy(model = status) }
    }

    /** What a failed answer says of the model, when it is the model's failure. */
    fun noteOf(error: ChatError) {
        val model = (error as? ChatError.Model)?.error ?: return
        host.reduce { it.copy(model = statusOf(error = model)) }
    }

    private fun statusOf(error: LlmError): ModelStatus = when (error) {
        LlmError.NoModel -> ModelStatus.NO_MODEL
        LlmError.NotEnoughMemory -> ModelStatus.NOT_ENOUGH_MEMORY
        LlmError.EngineFailed -> ModelStatus.FAILED
    }
}
