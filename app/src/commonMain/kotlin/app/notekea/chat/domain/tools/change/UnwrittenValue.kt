package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.YamlValues

/**
 * A property's value in words that no one wrote, which the person is asked for: the grammar makes the model write one,
 * so with none to give it writes that there is none ("none", "keine"). One the person leaves to the chat is taken: the
 * card shows it before it is written.
 */
internal object UnwrittenValue {
    /**
     * Why [step]'s value is not taken; null when it is written, left to the chat, or no word: a number, a day and
     * time, true or false.
     */
    suspend fun refusedOf(tool: String, step: PlannedStep, context: ToolContext): Refusal? {
        val value = step[ActionField.VALUE] ?: return null
        val isWord = value.any { it.isLetter() } && !YamlValues.isBooleanOrMoment(value.trim())
        if (!isWord || isWritten(value, step, context)) return null
        if (!context.wordsFor(WordsQuestions.LEFT_TO_CHAT).isNullOrEmpty()) return null

        return Refusal(
            "$tool: not added. The task does not write the value \"$value\", nor does anything you read. Write it as " +
                "the task does, a yes or no as true or false, and call $tool again, or ask the person for it with " +
                "ask_user.",
            isAsking = true
        )
    }

    // By the person, in the task or the memory, by a note for the same property, or by what the turn or the answer
    // before it was given.
    private fun isWritten(value: String, step: PlannedStep, context: ToolContext): Boolean {
        val property = step[ActionField.PROPERTY].orEmpty()

        val isVaults = context.notes
            .flatMap { it.metadata.properties }
            .any { held -> PropertyKeys.isSame(held.key, property) && held.value.texts.any { it.equals(value, true) } }

        val given = listOfNotNull(context.task.text, context.lastAnswer) +
            context.remembered.map { it.text } +
            context.reads.texts +
            context.passages.map { it.text } +
            context.web.pagesRead.map { it.text }

        return isVaults || given.any { MemoryLines.says(it, value) }
    }
}
