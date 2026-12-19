package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.TextFolder

/**
 * A note the person dictates ("anota en el diario de hoy que Samuel ganó el partido 3 a 1"): with no note and no page
 * to write it from, its text is what the task says, written as it is by the code and never by the model. A text of
 * other words is not dictated: the note still needs what to be written from.
 */
internal object DictatedNote {
    /** The text of [step] when nothing is there to write it from and every word of it is [request]'s; else null. */
    fun textOf(step: ActionStep, request: String): String? {
        val text = step.text?.trim().orEmpty()
        val words = wordsOf(text = text)
        val said = wordsOf(text = request).toSet()
        val isUnsourced = step.notes.isEmpty() && step.pages.isEmpty()
        val isSaid = words.isNotEmpty() && said.containsAll(elements = words)
        return if (isUnsourced && isSaid) text else null
    }

    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .toList()

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
}
