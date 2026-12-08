package app.notekea.chat.domain.loop

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.context.StepMemory
import app.notekea.core.llm.domain.LlmEngine
import kotlin.random.Random

/** What one turn's context holds (`ContextBudget`): the model's room for the loop, the prompt it always reads. */
internal object TurnBudget {
    suspend fun of(
        llmEngine: LlmEngine,
        fixed: String,
        replyTokens: Int,
        need: String,
        memory: StepMemory?,
        wholeLast: Int?
    ) = ContextBudget(
        llmEngine = llmEngine,
        tokens = ModelProfile.of(llmEngine = llmEngine).loopTokens,
        fixed = fixed,
        replyTokens = replyTokens,
        memory = memory,
        need = need,
        space = Random.nextLong().toString(),
        wholeLast = wholeLast
    )
}
