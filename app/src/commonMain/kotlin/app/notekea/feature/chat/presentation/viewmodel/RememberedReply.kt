package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.turn.AgentStep

internal class RememberedReply(private val replyLines: ReplyLines) {
    suspend fun under(card: AgentStep.Proposed, held: List<MemoryLine>, language: String?): AgentStep.Proposed {
        val kept = card.steps.mapNotNull { step ->
            step.text
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { MemoryLine(MemorySection.of(step.property.orEmpty()), it, null) }
        }

        val spoken = ReplyLanguage.named(language)
        val remembered = replyLines.remembered(kept.joinToString(SEPARATOR) { it.text }, spoken)
        val isFull = MemoryLines.leftOut(held + kept).isNotEmpty()

        val said = when {
            card.isAnswer -> card.summary
            isFull -> "$remembered ${replyLines.memoryFull(spoken)}"
            else -> remembered
        }

        return card.copy(
            summary = said,
            leftOut = card.leftOut + listOfNotNull(ActionProblem.MemoryFull.takeIf { isFull })
        )
    }

    private companion object {
        const val SEPARATOR = "; "
    }
}
