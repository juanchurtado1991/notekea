package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.app.DateTool

/** A value of a change the task does not write, told to the model once: called again, it is kept. */
internal object UnwrittenValues {
    /** What [tool] is told of [step]'s values the task does not write; null when there is none, or it was told. */
    fun of(tool: String, step: PlannedStep, context: ToolContext): String? =
        wordsOf(tool = tool, step = step, context = context)
            ?: dueOf(tool = tool, step = step, context = context)

    // A tag or a property name the task does not write, told once: the task may leave the word to the model.
    private fun wordsOf(tool: String, step: PlannedStep, context: ToolContext): String? {
        val words = context.task.lowercase()

        val unwritten = listOf(ActionField.TAG, ActionField.PROPERTY)
            .mapNotNull { step[it]?.trim('#') }
            .firstOrNull {
                it.lowercase() !in words
            } ?: return null

        if (!context.work.warn(about = "$tool words")) return null

        return "$tool: not added yet. The task does not write \"$unwritten\". When the task names it, use its " +
            "words as the task writes them; if the task leaves it to you, call $tool again."
    }

    // A due date neither the task writes nor the date tool gave, told once: "add a task 'buy beans'" got today, a
    // day nobody named (the user suite, 2026-12-08). Called again, it is kept, as the task may name its day in words.
    private fun dueOf(tool: String, step: PlannedStep, context: ToolContext): String? {
        val due = step[ActionField.DUE] ?: return null
        val isBacked = due in context.dates || due in context.task
        if (isBacked) return null

        val isTold = context.work.warn(about = "$tool due")
        if (!isTold) return null

        return "$tool: not added yet. The task writes no day for the due date $due. If it names one, call " +
            "${DateTool.NAME} with its words and use that date; if it names none, call $tool again without due."
    }
}
