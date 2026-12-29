package app.notekea.chat.domain.writing

import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.notes.domain.TextFolder

/**
 * What a rewrite of a note no longer says, line by line and sentence by sentence, however short and in any script: told
 * on the card, as leaving it out may be what was asked. A rewrite in other words, a translation above all, has no line
 * to compare, only how many it has.
 */
internal object GoneLines {
    // A sentence's end, in a script that writes a space after it or in one that does not.
    private val SENTENCE_END = Regex("(?<=[.!?؟।])\\s+|(?<=[。！？])")

    /** The lines of [body] that [written] leaves out, and the one-digit figures of those it words otherwise. */
    fun of(written: String, body: String): List<String> {
        if (KeptSentences.isInOtherWords(written, body)) return emptyList()

        // A line written as it was is itself alone: one of two alike left out is gone, and so is one whose words only
        // another line has.
        val fresh = sentencesOf(written).toMutableList()
        val changed = sentencesOf(body).filterNot { fresh.remove(it) }
        val now = fresh.joinToString("\n")
        val (gone, worded) = changed.partition { isGone(it, now) }

        val figures = digitsOf(now).toMutableList()
        return gone + worded.flatMap { digitsOf(it) }.filterNot { figures.remove(it) }
    }

    /** How many lines [body] has and [written] keeps, when these are other words and fewer lines; else null. */
    fun fewerIn(written: String, body: String): Pair<Int, Int>? {
        val before = linesOf(body).size
        val after = linesOf(written).size
        return (before to after).takeIf { after < before && KeptSentences.isInOtherWords(written, body) }
    }

    /** Whether [written] says [body] in other words, and not every line of it stays: nothing tells which are gone. */
    fun isReplaced(written: String, body: String): Boolean =
        KeptSentences.isInOtherWords(written, body) && !linesOf(written).containsAll(linesOf(body))

    // Whether half the words of [sentence] or more are not in [text].
    private fun isGone(sentence: String, text: String): Boolean {
        val words = TextFolder.missingIn("", sentence)
        return TextFolder.missingIn(text, sentence).size * 2 >= words.size
    }

    // Those of more digits are checked for the whole note, sums and all ([BackedFigures]).
    private fun digitsOf(text: String): List<String> = FigureValues.writtenIn(text).filter { it.length == 1 }

    private fun sentencesOf(text: String): List<String> = linesOf(text)
        .flatMap { it.split(SENTENCE_END) }
        .map { it.trim() }
        .filter { TextFolder.WORD.containsMatchIn(it) }

    // The lines of [text] that say something, without their marks.
    private fun linesOf(text: String): List<String> = text
        .lines()
        .map { LineEdit.textOf(it) }
        .filter { TextFolder.WORD.containsMatchIn(it) }
}
