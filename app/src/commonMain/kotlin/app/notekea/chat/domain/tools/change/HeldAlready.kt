package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.NoteProperties
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.TextFolder

/**
 * A property or a tag its notes have already as written: no change at all, and on the card one nobody asked for, as
 * when a follow-up brings back what the turn before it did.
 */
internal object HeldAlready {
    /** What the model is told of [step] when each of its notes holds it, unless one [before] it changes them. */
    fun unneeded(step: ActionStep, before: List<ActionStep>, context: ToolContext): String? {
        val notes = context.notes.filter {
            it.file.path in step.notes
        }

        val isTouched = before.any { earlier ->
            earlier.kind in HOLDING && earlier.notes.any { it in step.notes }
        }

        val isHeld = notes.isNotEmpty() && notes.all { isIn(note = it, step = step) }
        if (isTouched || !isHeld) return null

        val names = notes.joinToString { it.file.path.bare() }
        val what = step.tag?.let { "the tag $it" } ?: "${step.property}: ${step.value}"
        return "$names has $what already: nothing to change there. Go on with the rest of the task, or say it is so."
    }

    private fun isIn(note: NoteEntry, step: ActionStep): Boolean = when (step.kind) {
        ActionKind.SET_PROPERTY -> {
            val written = foldedOf(text = "${step.property?.trim()}: ${step.value?.trim()}")

            NoteProperties.of(note = note).any {
                foldedOf(text = it) == written
            }
        }

        ActionKind.ADD_TAG -> {
            val tag = foldedOf(text = MarkdownSyntax.tagNameOf(written = step.tag.orEmpty().trim()))

            note.metadata.tags.any {
                foldedOf(text = it) == tag
            }
        }

        else -> {
            false
        }
    }

    private fun foldedOf(text: String): String = TextFolder.fold(text = text).lowercase()

    private val HOLDING =
        setOf(ActionKind.SET_PROPERTY, ActionKind.ADD_TAG, ActionKind.REWRITE_NOTE)
}
