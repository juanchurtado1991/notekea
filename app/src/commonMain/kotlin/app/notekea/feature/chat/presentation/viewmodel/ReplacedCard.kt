package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.AgentStep

/** A card says every change of the one it takes the place of that it does not hold as it was. */
internal object ReplacedCard {
    fun of(step: AgentStep, waiting: List<ActionStep>): AgentStep {
        if (step !is AgentStep.Proposed) return step

        val held = step.steps
            .flatMap { partsOf(it) }
            .map { asAsked(it) }
            .toSet()

        val gone = waiting.mapNotNull { was ->
            val parts = partsOf(was).filterNot { asAsked(it) in held }
            if (parts.isEmpty()) null else was.copy(notes = parts.flatMap { it.notes })
        }

        return step.copy(leftOut = step.leftOut + gone.map { ActionProblem.NotCarried(it) })
    }

    // The notes of a new one are what it is written from, not where it goes.
    private fun partsOf(step: ActionStep): List<ActionStep> {
        val isWhole = step.kind in ActionKind.NEW_FILES || step.notes.isEmpty()
        return if (isWhole) listOf(step) else step.notes.map { step.copy(notes = listOf(it)) }
    }

    // Without what the app works out or the chat writes for it, which is other each time.
    private fun asAsked(step: ActionStep): ActionStep = step.copy(
        text = step.text.takeUnless { step.kind == ActionKind.MAKE_CARDS },
        line = step.line.takeUnless { step.kind.isComposed },
        pages = step.pages.map { it.named() },
        content = step.content.takeIf { step.isGiven || step.kind == ActionKind.NOTES_FROM_TEXT }.orEmpty(),
        dropped = emptyList(),
        gone = emptyList(),
        fewerLines = null,
        isReplaced = false,
        unsaid = emptyList(),
        unbacked = emptyList(),
        places = emptyMap(),
        overwritten = emptyMap()
    )
}
