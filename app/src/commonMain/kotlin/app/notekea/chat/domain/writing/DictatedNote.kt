package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.TextFolder

/**
 * A note the person dictates, with no note or page to write it from: its text is the task's words, written by the code,
 * never by the model.
 */
internal object DictatedNote {
    /** The text of [step] when nothing is there to write it from and every word of it is [request]'s; else null. */
    fun textOf(step: ActionStep, request: String): String? {
        val text = step.text?.trim().orEmpty()
        val words = wordsOf(text)
        val said = wordsOf(request).toSet()
        val isUnsourced = step.notes.isEmpty() && step.pages.isEmpty()
        val isSaid = words.isNotEmpty() && said.containsAll(words)
        return if (isUnsourced && isSaid) text else null
    }

    private fun wordsOf(text: String): List<String> = TextFolder.words(text)
}
