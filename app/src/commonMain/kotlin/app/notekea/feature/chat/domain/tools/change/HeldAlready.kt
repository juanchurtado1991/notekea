package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.writing.NoteProperties

internal object HeldAlready {
    fun unneeded(step: ActionStep, before: List<ActionStep>, context: ToolContext): String? {
        val notes = context.notes.filter {
            it.file.path in step.notes
        }

        val isTouched = before.any { earlier ->
            earlier.kind in HOLDING && earlier.notes.any { it in step.notes }
        }

        val isHeld = notes.isNotEmpty() && notes.all { isIn(it, step) }
        if (isTouched || !isHeld) return null

        val names = notes.joinToString { it.file.path.bare() }
        val what = step.tag?.let { "the tag $it" } ?: "${step.property}: ${step.value}"
        return "$names has $what already: nothing to change there. Go on with the rest of the task, or say it is so."
    }

    /** Told once of an added task whose text is already open in the note. */
    fun taskOf(step: ActionStep, before: List<ActionStep>, context: ToolContext): Refusal? {
        if (step.kind != ActionKind.ADD_TASK) return null

        val note = step.notes.singleOrNull() ?: return null
        val text = TaskMatch.plain(step.text.orEmpty())
        val isOfIt = { one: ActionStep -> note in one.notes && TaskMatch.plain(one.text.orEmpty()) == text }
        val isDone = before.any { it.kind == ActionKind.COMPLETE_TASK && isOfIt(it) }

        val there = TaskMatch
            .tasksOf(note, context.notes, before.filter { it.kind != ActionKind.ADD_TASK })
            .firstOrNull { !it.isDone && TaskMatch.plain(it.text) == text }

        val isOfWritten = context.reading?.let { it.touchesNotes && !it.isToAdd } ?: false
        val isThatOne = there != null && (isOfWritten || there.date == null)
        if (!isThatOne || isDone || !context.work.told.add(Told.TASK_THERE, "${note.value}\n$text")) return null

        val told = "${note.bare()} has this task still to do: \"- [ ] ${TaskMatch.textOf(there)}\". To change it, " +
            "call ${ChangeTools.changeLine.name} with that line; call ${ChangeTools.addTask.name} again only when " +
            "the task asks for one more like it."

        return Refusal(told, isOnce = true)
    }

    private fun isIn(note: NoteEntry, step: ActionStep): Boolean = when (step.kind) {
        ActionKind.SET_PROPERTY -> {
            val written = TextFolder.fold("${step.property?.trim()}: ${step.value?.trim()}")

            NoteProperties.of(note = note).any {
                TextFolder.fold(it) == written
            }
        }

        ActionKind.ADD_TAG -> {
            val tag = TextFolder.fold(MarkdownSyntax.tagNameOf(step.tag.orEmpty().trim()))

            note.metadata.tags.any {
                TextFolder.fold(it) == tag
            }
        }

        else -> {
            false
        }
    }

    private val HOLDING = setOf(ActionKind.SET_PROPERTY, ActionKind.ADD_TAG, ActionKind.REWRITE_NOTE)
}
