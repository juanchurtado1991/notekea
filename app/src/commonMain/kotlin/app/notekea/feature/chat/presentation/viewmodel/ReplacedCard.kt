package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.writing.NoteDraft

/** A card says every change of the one it takes the place of that it does not hold as it was. */
internal object ReplacedCard {
    fun of(step: AgentStep, waiting: List<ActionStep>): AgentStep {
        if (step !is AgentStep.Proposed) return step

        val held = asksOf(step.steps).flatMap { (_, asks) -> asks }.toSet()

        val gone = asksOf(waiting)
            .filter { (_, asks) -> asks.none { it in held } }
            .groupBy({ (part, _) -> part.of }, { (part, _) -> part.step })
            .map { (at, parts) ->
                waiting[at].copy(notes = parts.flatMap { it.notes }, content = parts.flatMap { it.content })
            }

        return step.copy(leftOut = step.leftOut + gone.map { ActionProblem.NotCarried(it) })
    }

    private class Part(val of: Int, val step: ActionStep)

    private data class Ask(val step: ActionStep, val madeThere: List<Boolean>)

    private fun asksOf(steps: List<ActionStep>): List<Pair<Part, Set<Ask>>> = steps.flatMapIndexed { at, step ->
        val before = steps.take(at)
        partsOf(step).map { Part(at, it) to asksOf(it, before) }
    }

    private fun partsOf(step: ActionStep): List<ActionStep> = when {
        step.kind == ActionKind.CLIP_URL && step.content.isNotEmpty() -> {
            step.content.map { step.copy(content = listOf(it)) }
        }

        // The notes of a new one are what it is written from, not where it goes.
        step.kind in ActionKind.NEW_FILES || step.notes.isEmpty() -> {
            listOf(step)
        }

        else -> {
            step.notes.map { step.copy(notes = listOf(it)) }
        }
    }

    // Two when the app marked its text: a new card may ask it as it was asked or as the one before showed it.
    private fun asksOf(step: ActionStep, before: List<ActionStep>): Set<Ask> {
        val asked = PlanPaths.atStart(asAsked(step), before)
        val madeThere = step.needed.map { PlanPaths.originOf(it, before).maker != null }

        val texts = setOf(asked.text, step.unmarked ?: asked.text)
        return texts.map { Ask(asked.copy(text = it), madeThere) }.toSet()
    }

    // Without what the app works out or the chat writes for it, which is other each time.
    private fun asAsked(step: ActionStep): ActionStep = step.copy(
        text = step.text.takeUnless { step.kind == ActionKind.MAKE_CARDS },
        unmarked = null,
        line = step.line.takeUnless { step.kind.isComposed },
        pages = step.pages.map { it.named() },
        content = contentOf(step),
        dropped = emptyList(),
        gone = emptyList(),
        fewerLines = null,
        isReplaced = false,
        unsaid = emptyList(),
        unbacked = emptyList(),
        isCut = false,
        places = emptyMap(),
        overwritten = emptyMap()
    )

    private fun contentOf(step: ActionStep): List<NoteDraft> = when {
        step.kind == ActionKind.CLIP_URL -> step.content.map { it.copy(text = "") }
        step.isGiven || step.kind == ActionKind.NOTES_FROM_TEXT -> step.content
        else -> emptyList()
    }
}
