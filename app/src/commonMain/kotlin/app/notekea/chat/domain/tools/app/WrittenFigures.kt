package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.TextFolder

/**
 * Every line that writes a word, with its figure, and their total, gathered by the app so the model neither finds nor
 * adds them.
 */
internal object WrittenFigures {
    /**
     * What count says of [word] in [texts] (each note's name and text), found in [place]; null when none writes it.
     * With [only], just the lines that write it too, or whose heading does.
     */
    fun of(
        word: String,
        place: String,
        texts: List<Pair<String, String>>,
        only: String = ""
    ): String? {
        val words = TextFolder.words(word, MIN_WORD)
        if (words.isEmpty()) return null

        val written = texts.flatMap { (note, text) ->
            linesOf(note, text, words)
        }

        if (written.isEmpty()) return null

        val wanted = TextFolder.fold(only)

        val picked = written.filter {
            wanted in TextFolder.fold(it.text) || wanted in TextFolder.fold(it.heading.orEmpty())
        }

        val lines = picked.ifEmpty { written }

        val among = when {
            only.isEmpty() -> ""
            picked.isEmpty() -> ", none with \"$only\""
            else -> ", only those with \"$only\""
        }

        val figures = lines.filter { it.figure != null }

        val shown = figures.ifEmpty { lines }.take(MOST_LINES)

        val listed = shown.joinToString("\n") { line ->
            val under = line.heading?.let { ", under \"$it\"" }.orEmpty()
            "- ${line.note}$under: ${line.text}"
        }

        val more = (figures.ifEmpty { lines }.size - shown.size)
            .takeIf { it > 0 }
            ?.let { "\n(and $it more)" }
            .orEmpty()

        val total = figures
            .takeIf { it.size > 1 }
            ?.let { "\nThese ${it.size} figures add up to ${sumOf(it)}." }
            .orEmpty()

        return "count: \"$word\" is written on ${figures.ifEmpty { lines }.size} lines in $place$among:\n" +
            listed + more + total
    }

    // What the figures of [lines] add up to, as a person writes it: 10.1 and 20.2 are 30.3.
    private fun sumOf(lines: List<Line>): String {
        val total = lines.sumOf {
            it.figure ?: 0.0
        }

        return Arithmetic.written(total)
    }

    private fun linesOf(note: String, text: String, words: List<String>): List<Line> {
        val headings = text
            .lines()
            .runningFold(initial = null as String?) { heading, line ->
                LineMarks.of(line = line).run {
                    if (isHeading) headingTitle else heading
                }
            }.drop(1)

        return text.lines().mapIndexedNotNull { index, line ->
            val folded = TextFolder.fold(line)

            val isWritten = !LineMarks.of(line).isHeading && words.all {
                it in folded
            }

            if (isWritten) {
                Line(
                    note,
                    heading = headings[index],
                    text = line.trim().take(LINE_CHARS),
                    figure = figureOf(
                        folded,
                        words.last()
                    )
                )
            } else {
                null
            }
        }
    }

    // The figure right before the word ("10 points"), else right after it ("Spent: 6,400 yen", "points: 10"):
    // "Homework 1 (10 points), 27 August" read 27, the number after the word, for its 10 (T6).
    private fun figureOf(line: String, word: String): Double? {
        val after = Regex("${Regex.escape(word)}\\w*[^\\p{L}\\p{N}]{1,4}($NUMBER)")
        val before = Regex("($NUMBER)\\s+${Regex.escape(word)}")

        val written = before
            .find(line)
            ?.groupValues
            ?.get(1)
            ?: after
                .find(line)
                ?.groupValues
                ?.get(1)

        return written?.let { FigureValues.valueOf(it) }
    }

    private class Line(
        val note: String,
        val text: String,
        val heading: String?,
        val figure: Double?
    )

    private const val MIN_WORD = 3
    private const val MOST_LINES = 40
    private const val LINE_CHARS = 160
    private const val NUMBER = "\\d[\\d.,]*\\d|\\d"
}
