package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatError
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelReadiness

/** Whether the chat's model is there and fits this computer: asked when the chat starts or the model changes. */
internal class ChatModelCheck(
    private val llmEngine: LlmEngine,
    private val host: ChatHost
) {
    suspend fun check() {
        val status = when (val ready = llmEngine.readiness()) {
            is Outcome.Success -> {
                val info = ready.value
                host.reduce { it.copy(tier = info.tier) }
                ModelReadiness.READY
            }

            is Outcome.Failure -> {
                ModelReadiness.of(error = ready.error)
            }
        }

        host.reduce { it.copy(model = status) }
    }

    /** What a failed answer says of the model, when it is the model's failure. */
    fun noteOf(error: ChatError) {
        val model = (error as? ChatError.Model)?.error ?: return
        host.reduce { it.copy(model = ModelReadiness.of(error = model)) }
    }

    /**
     * A turn that ended with [error], when it is not the model's: a model that failed answers again, so the chat is
     * ready. Only a failure is lifted; a missing model or one too big stays as it was found.
     */
    fun noteEnded(error: ChatError?) {
        if (error is ChatError.Model) return

        host.reduce {
            if (it.model == ModelReadiness.FAILED) it.copy(model = ModelReadiness.READY) else it
        }
    }
}
