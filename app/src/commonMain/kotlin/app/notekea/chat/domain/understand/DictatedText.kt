package app.notekea.chat.domain.understand

import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.TextFolder

/**
 * Moves a text dictated on the request's own line ("anota esto: …") to the line under it, where [TurnTask.given]
 * reads it.
 */
internal class DictatedText(private val words: WordsReader) {
    /** [task] with what it dictates after a colon on a line of its own; as it is when it dictates nothing. */
    suspend fun of(task: TurnTask): TurnTask {
        val said = task.said.substringBefore("\n\n")
        val colon = COLON.find(said)

        // A choice's words are the app's own, with their colon.
        val isRead = task.given != null || task.choice != null
        if (colon == null || isRead) return task

        val text = said.substring(colon.range.last)

        // What is after the colon whole: "llamada Reunión: martes" names a note, and dictates nothing.
        // Of a long text the words copied are its first ones.
        val dictated = words
            .of(WordsQuestions.DICTATED, said)
            ?.values
            ?.first()
            .orEmpty()

        val isDictated = dictated.isNotEmpty() && foldedOf(text).startsWith(foldedOf(dictated))

        if (!isDictated) return task

        return task.copy(said.take(n = colon.range.first + 1) + "\n" + text + task.said.drop(said.length))
    }

    /**
     * [task], which asks for a new note, with the one line under its first joined to it when that line goes on with the
     * request ("with a table of prices"): [TurnTask.given] would write it as the note's text.
     */
    suspend fun requestOf(task: TurnTask): TurnTask {
        val said = task.said.trim()
        val lines = said.lines()

        // Several lines, or one after a colon, are the text itself: joined by a wrong reading, it would be lost.
        val isUnsure = lines.size == 2 && !lines.first().trimEnd().endsWith(':')
        if (!isUnsure || task.choice != null) return task

        val dictated = words.of(WordsQuestions.DICTATED, said) ?: return task
        val isRequest = dictated.values.all { it.isEmpty() }

        return if (isRequest) task.copy(said = lines.joinToString(" ") { it.trim() }) else task
    }

    private fun foldedOf(text: String): String = TextFolder.fold(text).trim()

    private companion object {
        // A colon and the words after it: neither an hour nor an address.
        val COLON = Regex(":[ \\t]+\\S")
    }
}
