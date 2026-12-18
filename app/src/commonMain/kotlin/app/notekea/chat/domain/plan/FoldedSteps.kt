package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.RelativePath

/**
 * A card's earlier steps on a note that a whole rewrite of it takes in: the text they add or write is written again
 * with the note, and they leave the card, which shows one change of the note (held-out 16, 2026-12-17).
 */
object FoldedSteps {
    private val FOLDED = setOf(ActionKind.APPEND_TEXT, ActionKind.REWRITE_NOTE)
    private const val PARAGRAPH = "\n\n"

    /** Whether [step] is one a rewrite of [note] takes in. */
    fun isFolded(step: ActionStep, note: RelativePath): Boolean =
        step.kind in FOLDED && step.notes.singleOrNull() == note

    /** [body], the note's as it is now, as the steps of [earlier] a rewrite of [note] takes in leave it. */
    fun bodyOf(body: String, note: RelativePath, earlier: List<ActionStep>): String = earlier
        .filter { isFolded(step = it, note = note) }
        .fold(initial = body) { text, step ->
            if (step.kind == ActionKind.REWRITE_NOTE) {
                step.content.firstOrNull()?.text ?: text
            } else {
                text.trimEnd() + PARAGRAPH + step.text.orEmpty().trim()
            }
        }
}
