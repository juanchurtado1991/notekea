package app.notekea.feature.chat.domain.understand

import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.model.WordsReader
import app.notekea.feature.chat.domain.turn.TurnTask

internal class DictatedText(private val words: WordsReader) {
    suspend fun of(task: TurnTask): TurnTask {
        val under = task.said.trim().substringAfter('\n', "")
        return if (under.isBlank()) dictated(task) else task.copy(how = howIn(task.said))
    }

    private suspend fun howIn(said: String): String = words
        .of(WordsQuestions.HOW_WRITTEN, TextEnds.of(said))
        ?.values
        ?.first()
        .orEmpty()

    private suspend fun dictated(task: TurnTask): TurnTask {
        val said = task.said.substringBefore("\n\n")
        val colon = COLON.find(said)

        val isRead = task.given != null || task.choice != null
        if (colon == null || isRead) return task

        val text = said.substring(colon.range.last)

        val dictated = words
            .of(WordsQuestions.DICTATED, said)
            ?.values
            ?.first()
            .orEmpty()

        val isDictated = dictated.isNotEmpty() && foldedOf(text).startsWith(foldedOf(dictated))

        if (!isDictated) return task

        return task.copy(said.take(n = colon.range.first + 1) + "\n" + text + task.said.drop(said.length))
    }

    private fun foldedOf(text: String): String = TextFolder.fold(text).trim()

    private companion object {
        val COLON = Regex(":[ \\t]+\\S")
    }
}
