package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A tag or a property name the task does not write, told once: the task may leave the word to the model. A property
 * every note of the step already has is the notes' own name, not a word the model chose: "ponle 5 estrellas a
 * sapiens" is Sapiens' `rating` (the third held-out batch's 4, 2026-12-10, asked back which property).
 */
internal object UnwrittenWords {
    /** What [tool] is told of [step]'s word the task does not write; null when there is none, or it was told. */
    fun of(tool: String, step: PlannedStep, context: ToolContext): String? {
        val words = context.task.lowercase()

        val unwritten = listOf(ActionField.TAG, ActionField.PROPERTY)
            .mapNotNull { step[it]?.trim('#') }
            .firstOrNull {
                it.lowercase() !in words
            } ?: return null

        if (isHeld(step = step, context = context)) return null
        if (!context.work.warn(about = "$tool words")) return null

        return "$tool: not added yet. The task does not write \"$unwritten\". When the task names it, use its " +
            "words as the task writes them; if the task leaves it to you, call $tool again."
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
