package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.markdown.LineMarks

/**
 * Every line that writes a word, with the figure it is written with, and what those figures add up to: the fourteen
 * "Spent" of a journal, all of them. The app gathers them, so the model neither finds nor adds them.
 */
internal object WrittenFigures {
    /** What count says of [word] in [texts] (each note's name and text), found in [place]; null when none writes it. */
    fun of(
        word: String,
        place: String,
        texts: List<Pair<String, String>>,
        task: String = ""
    ): String? {
        val words = word
            .lowercase()
            .split(NOT_WORD)
            .filter { it.length >= MIN_WORD }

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

        val part = partOf(figures, task, words)

        return "count: \"$word\" is written on ${figures.ifEmpty { lines }.size} lines in $place:\n" +
            listed + more + total + part
    }

    // The lines a word of the task picks out, added apart: "how much did I spend in Kyoto" was answered with every
    // day's spending (T5, 211.5 for 210). The first word of the task some figure lines write and some do not.
    private fun partOf(figures: List<Line>, task: String, words: List<String>): String {
        val asked = task
            .lowercase()
            .split(NOT_WORD)
            .filter {
                it.length >= MIN_TASK_WORD &&
                    it !in words &&
                    it !in COMMON
            }

        val (word, picked) = asked
            .asSequence()
            .map { candidate ->
                candidate to figures.filter {
                    val under = it.heading?.lowercase().orEmpty()
                    candidate in it.text.lowercase() || candidate in under
                }
            }.firstOrNull { (_, picked) ->
                picked.isNotEmpty() && picked.size < figures.size
            } ?: return ""

        val rest = figures - picked.toSet()

        return "\nOf them, the ${picked.size} that write \"$word\" add up to " +
            "${sumOf(picked)}, and the other ${rest.size} to ${sumOf(rest)}: count only those " +
            "the task asks for."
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
            val folded = line.lowercase()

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
    private const val MIN_TASK_WORD = 4
    private const val MOST_LINES = 40
    private const val LINE_CHARS = 160
    private const val NUMBER = "\\d[\\d.,]*\\d|\\d"

    private val NOT_WORD = Regex("[^\\p{L}\\p{N}]+")

    // Words of a question that pick out no lines: "how much did I spend in total".
    private val COMMON = setOf(
        "what",
        "much",
        "many",
        "does",
        "have",
        "total",
        "with",
        "from",
        "that",
        "this",
        "these",
        "those",
        "were",
        "there",
        "they",
        "their",
        "notes",
        "note",
        "adds",
        "count",
        "spend",
        "spent",
        "points",
        "cuánto",
        "cuanto",
        "cuántos",
        "cuantos",
        "cuántas",
        "cuantas",
        "suma",
        "nota",
        "notas",
        "todo",
        "todos",
        "todas",
        "gasté",
        "gaste",
        "tengo",
        "para",
        "desde",
        "hasta",
        "sobre",
        "entre"
    )
}
