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
                ModelReadiness.of(ready.error)
            }
        }

        host.reduce { it.copy(model = status) }
    }

    /** What a failed answer says of the model, when it is the model's failure. */
    fun noteOf(error: ChatError) {
        val model = (error as? ChatError.Model)?.error ?: return
        host.reduce { it.copy(model = ModelReadiness.of(model)) }
    }

    /**
     * Notes a turn that ended with [error]: a model that answers again after failing makes the chat ready; a missing or
     * too-big model stays as found.
     */
    fun noteEnded(error: ChatError?) {
        if (error is ChatError.Model) return

        host.reduce {
            if (it.model == ModelReadiness.FAILED) it.copy(model = ModelReadiness.READY) else it
        }
    }
}
