package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.memory.domain.MemoryLines

/**
 * A tag or a property name the task does not write, told once: the task may leave the word to the model. A property
 * every note of the step already has is the notes' own name, not a word the model chose: "ponle 5 estrellas a
 * sapiens" is Sapiens' `rating` (the third held-out batch's 4, 2026-12-10, asked back which property).
 */
internal object UnwrittenWords {
    /** What [tool] is told of [step]'s word the task does not write; null when there is none, or it was told. */
    fun of(tool: String, step: PlannedStep, context: ToolContext): String? {
        val tag = step[ActionField.TAG]
            ?.trim('#')
            ?.takeIf {
                it.lowercase() !in context.task.lowercase()
            }

        // A property is a word of its own: "I finished reading Sapiens, mark it" wrote no "read", and one was set
        // beside its finished: false (practice, 2026-12-16).
        val property = step[ActionField.PROPERTY]?.takeIf {
            !MemoryLines.says(text = context.task, said = it)
        }

        val unwritten = tag ?: property ?: return null

        if (isHeld(step = step, context = context)) return null
        if (!context.work.warn(about = "$tool words")) return null

        val own = if (tag == null) ownOf(step = step, context = context) else ""

        return "$tool: not added yet. The task does not write \"$unwritten\".$own When the task names it, use its " +
            "words as the task writes them; if the task leaves it to you, call $tool again."
    }

    // The properties the step's notes have, as one of them may be what the task means.
    private fun ownOf(step: PlannedStep, context: ToolContext): String {
        val paths = step.notes.mapNotNull { context.noteNamed(name = it) }.toSet()

        val keys = context
            .notes
            .filter {
                it.file.path in paths
            }
            .flatMap { it.metadata.properties }
            .map { it.key }
            .distinct()

        if (keys.isEmpty()) return ""

        return " The notes have ${keys.joinToString()}: when one of those says what the task means, " +
            "call ${step.kind.written} with it."
    }

    // Whether the step's property is one each note it names has, spelt as the note spells it (a "rating" beside a
    // note's "Rating" would be a second key), each note found as the change will find it (the review of 2026-12-11).
    private fun isHeld(step: PlannedStep, context: ToolContext): Boolean {
        val property = step[ActionField.PROPERTY] ?: return false

        return step.notes.isNotEmpty() && step.notes.all { name ->
            val path = context.noteNamed(name = name)

            context
                .notes
                .firstOrNull { it.file.path == path }
                ?.metadata
                ?.properties
                ?.any { it.key == property } == true
        }
    }
}
