package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.figures.FigureValues
import app.notekea.core.notes.domain.files.TextFolder

internal object GoneLines {
    private val SENTENCE_END = Regex("(?<=[.!?؟।])\\s+|(?<=[。！？])")

    fun of(written: String, body: String): List<String> {
        if (KeptSentences.isInOtherWords(written, body)) return emptyList()

        val fresh = sentencesOf(written).toMutableList()
        val changed = sentencesOf(body).filterNot { fresh.remove(it) }
        val now = fresh.joinToString("\n")
        val (gone, worded) = changed.partition { isGone(it, now) }

        val figures = digitsOf(now).toMutableList()
        return gone + worded.flatMap { digitsOf(it) }.filterNot { figures.remove(it) }
    }

    fun fewerIn(written: String, body: String): Pair<Int, Int>? {
        val before = linesOf(body).size
        val after = linesOf(written).size
        return (before to after).takeIf { after < before && KeptSentences.isInOtherWords(written, body) }
    }

    fun isReplaced(written: String, body: String): Boolean =
        KeptSentences.isInOtherWords(written, body) && !linesOf(written).containsAll(linesOf(body))

    private fun isGone(sentence: String, text: String): Boolean {
        val words = TextFolder.missingIn("", sentence)
        return TextFolder.missingIn(text, sentence).size * 2 >= words.size
    }

    private fun digitsOf(text: String): List<String> = FigureValues.writtenIn(text).filter { it.length == 1 }

    private fun sentencesOf(text: String): List<String> = linesOf(text)
        .flatMap { it.split(SENTENCE_END) }
        .map { it.trim() }
        .filter { TextFolder.WORD.containsMatchIn(it) }

    private fun linesOf(text: String): List<String> = text
        .lines()
        .map { LineEdit.textOf(it) }
        .filter { TextFolder.WORD.containsMatchIn(it) }
}
