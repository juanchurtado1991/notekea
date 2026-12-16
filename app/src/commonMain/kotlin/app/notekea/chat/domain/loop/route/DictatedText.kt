package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.chat.domain.tool.words.WordsReader
import app.notekea.core.notes.domain.TextFolder

/**
 * A text dictated on the request's own line ("anota esto: el dentista me dijo q vuelva en marzo") put on the line
 * under it, where the text a request gives its note is read ([PastedText]) and written as the person said it.
 */
internal class DictatedText(private val words: WordsReader) {
    /** [task] with what it dictates after a colon on a line of its own; as it is when it dictates nothing. */
    suspend fun of(task: String): String {
        val said = task.substringBefore(delimiter = "\n\n")
        val colon = COLON.find(input = said)

        // The web's offer taken is the app's own sentence, with its colon.
        val isRead = PastedText.of(request = task) != null || WebAsked.isOfferTaken(task = task)
        if (colon == null || isRead) return task

        val text = said.substring(startIndex = colon.range.last)

        // What is after the colon whole: "llamada Reunión: martes" names a note, and dictates nothing.
        // Of a long text the words copied are its first ones.
        val dictated = words
            .of(question = WordsQuestions.DICTATED, text = said)
            ?.values
            ?.first()
            .orEmpty()

        val isDictated =
            dictated.isNotEmpty() && foldedOf(text).startsWith(prefix = foldedOf(dictated))

        if (!isDictated) return task

        return said.take(n = colon.range.first + 1) + "\n" + text + task.drop(n = said.length)
    }

    private fun foldedOf(text: String): String = TextFolder.fold(text = text).trim()

    private companion object {
        // A colon and the words after it: neither an hour nor an address.
        val COLON = Regex(pattern = ":[ \\t]+\\S")
    }
}
