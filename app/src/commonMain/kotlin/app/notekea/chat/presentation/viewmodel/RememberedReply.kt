package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection

/**
 * The reply under memory lines kept at once ("remember that…"), written by code in the chat's language, as the
 * model's summary is worded for a card to confirm. When the memory no longer fits in what a turn is given, the reply
 * says it for the turns that follow, and the card for the person.
 */
internal class RememberedReply(private val replyLines: ReplyLines) {
    suspend fun under(card: AgentStep.Proposed, held: List<MemoryLine>, language: String?): AgentStep.Proposed {
        val kept = card.steps.mapNotNull { step ->
            step.text
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { MemoryLine(MemorySection.of(step.property.orEmpty()), it, null) }
        }

        val spoken = ReplyLanguage.named(language)
        val said = replyLines.remembered(kept.joinToString(SEPARATOR) { it.text }, spoken)
        val isFull = MemoryLines.leftOut(held + kept).isNotEmpty()

        if (!isFull) return card.copy(summary = said)

        return card.copy(
            summary = "$said ${replyLines.memoryFull(spoken)}",
            leftOut = card.leftOut.filter { it != ActionProblem.MemoryFull }
        )
    }

    private companion object {
        const val SEPARATOR = "; "
    }
}
