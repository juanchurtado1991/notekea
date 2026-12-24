package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection

/**
 * The reply under memory lines kept at once ("remember that…"), written by code in the chat's language, as the
 * model's summary is worded for a card to confirm; it says when the memory no longer fits in what a turn is given.
 */
internal class RememberedReply(private val replyLines: ReplyLines) {
    suspend fun of(steps: List<ActionStep>, held: List<MemoryLine>, language: String?): String {
        val kept = steps.mapNotNull { step ->
            step.text
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { MemoryLine(MemorySection.of(step.property.orEmpty()), it, null) }
        }

        val spoken = ReplyLanguage.named(language)
        val said = replyLines.remembered(kept.joinToString(SEPARATOR) { it.text }, spoken)
        val isFull = MemoryLines.leftOut(held + kept).isNotEmpty()

        return if (isFull) "$said ${replyLines.memoryFull(spoken)}" else said
    }

    private companion object {
        const val SEPARATOR = "; "
    }
}
