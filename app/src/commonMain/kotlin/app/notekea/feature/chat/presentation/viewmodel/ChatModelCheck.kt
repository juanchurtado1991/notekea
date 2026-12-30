package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.feature.chat.domain.ChatError

internal class ChatModelCheck(private val llmEngine: LlmEngine, private val host: ChatHost) {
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

    fun noteEnded(error: ChatError?) {
        if (error is ChatError.Model) return

        host.reduce {
            if (it.model == ModelReadiness.FAILED) it.copy(model = ModelReadiness.READY) else it
        }
    }
}
