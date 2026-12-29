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
     * The lines a word of the [task] picks out are added apart too; [vault] holds every note's folded text.
     */
    fun of(
        word: String,
        place: String,
        texts: List<Pair<String, String>>,
        task: String = "",
        vault: Collection<String> = emptyList()
    ): String? {
        val words = TextFolder.words(word, MIN_WORD)
        if (words.isEmpty()) return null

        val lines = texts.flatMap { (note, text) ->
            linesOf(note, text, words)
        }

        if (lines.isEmpty()) return null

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

        // The notes with none of these lines: a word many of them write too is a common one, and picks out nothing.
        val others = vault.filterNot { text -> words.all { it in text } }

        return "count: \"$word\" is written on ${figures.ifEmpty { lines }.size} lines in $place:\n" +
            listed + more + total + partsOf(figures, TextFolder.words(task, MIN_TASK_WORD) - words.toSet(), others)
    }

    // The lines each word of the task picks out, added apart: "how much did I spend in Kyoto" was answered with every
    // day's spending. Every word that some figure lines write and some do not: the first alone could be "total", with
    // Kyoto's sum never told.
    private fun partsOf(figures: List<Line>, asked: List<String>, others: List<String>): String = asked
        .asSequence()
        .map { word -> word to figures.filter { it.writes(word) } }
        .filter { (word, picked) ->
            picked.isNotEmpty() && picked.size < figures.size && !isCommon(word, others)
        }.distinctBy { (_, picked) -> picked }
        .take(MOST_PARTS)
        .joinToString("") { (word, picked) ->
            val rest = figures - picked.toSet()

            "\nOf them, the ${picked.size} that write \"$word\" add up to ${sumOf(picked)}, and the other " +
                "${rest.size} to ${sumOf(rest)}: count only those the task asks for."
        }

    private fun isCommon(word: String, others: List<String>): Boolean =
        others.count { word in it } > maxOf(FEW_NOTES, others.size / COMMON_SHARE)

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
    ) {
        fun writes(word: String): Boolean = word in TextFolder.fold(text) || word in TextFolder.fold(heading.orEmpty())
    }

    private const val MIN_WORD = 3
    private const val MIN_TASK_WORD = 4

    // A common word is written in more than one of these many notes, and in more than a few.
    private const val COMMON_SHARE = 4
    private const val FEW_NOTES = 3
    private const val MOST_LINES = 40
    private const val MOST_PARTS = 4
    private const val LINE_CHARS = 160
    private val NUMBER = "${FigureValues.MIXED}|\\d[\\d.,]*\\d|\\d"
}
