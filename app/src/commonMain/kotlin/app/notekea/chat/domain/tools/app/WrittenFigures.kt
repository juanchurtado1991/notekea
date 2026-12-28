package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader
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

        val total = figures
            .takeIf { it.size > 1 }
            ?.let { "\nThese ${it.size} figures add up to ${sumOf(it)}." }
            .orEmpty()

        // The notes with none of these lines: a word many of them write too is a common one, and picks out nothing.
        val others = vault.filterNot { text -> words.all { it in text } }

        return "count: \"$word\" is written on ${figures.ifEmpty { lines }.size} lines in $place:\n" +
            listed(figures.ifEmpty { lines }) +
            total +
            partsOf(figures, TextFolder.words(task, MIN_TASK_WORD) - words.toSet(), others) +
            unreadOf(lines, word) +
            FigureSum.unclearOf(figures.mapNotNull { it.figure })?.let { "\n$it." }.orEmpty()
    }

    private fun listed(lines: List<Line>): String {
        val shown = lines.take(MOST_LINES).joinToString("\n") { line ->
            val under = line.heading?.let { ", under \"$it\"" }.orEmpty()
            "- ${line.note}$under: ${line.text}"
        }

        val left = lines.size - MOST_LINES
        return if (left > 0) "$shown\n(and $left more)" else shown
    }

    // The lines that write the word and a figure apart from it: whether it is the word's is not known, so it is said.
    private fun unreadOf(lines: List<Line>, word: String): String {
        val (added, others) = lines.partition { it.figure != null }
        val unread = others.filter { it.hasFigures }
        if (added.isEmpty() || unread.isNotEmpty()) return ""

        return "\nNot added, as their figure is not beside \"$word\":\n${listed(unread)}"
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

    private fun sumOf(lines: List<Line>): String = FigureSum.of(lines.mapNotNull { it.figure })

    private fun linesOf(note: String, text: String, words: List<String>): List<Line> {
        val headings = text
            .lines()
            .runningFold(initial = null as String?) { heading, line ->
                LineMarks.of(line = line).run {
                    if (isHeading) headingTitle else heading
                }
            }.drop(1)

        val reader = FigureReader(text)

        return text.lines().mapIndexedNotNull { index, line ->
            val folded = TextFolder.fold(line)

            val isWritten = !LineMarks.of(line).isHeading && words.all {
                it in folded
            }

            if (isWritten) {
                val figures = reader.allIn(folded)

                Line(
                    note,
                    text = line.trim().take(LINE_CHARS),
                    hasFigures = figures.isNotEmpty(),
                    heading = headings[index],
                    figure = figureOf(folded, words.last(), figures)
                )
            } else {
                null
            }
        }
    }

    // The figure the word names ("Day 3 spent: 40"), else the one right before it ("10 points"), else the one right
    // after it ("points 10"): "Homework 1 (10 points), 27 August" read 27, the number after the word, for its 10 (T6).
    private fun figureOf(line: String, word: String, figures: List<Figure>): Figure? {
        val mentions = Regex("${Regex.escape(word)}\\w*").findAll(line).map { it.range }.toList()

        // Each figure after the word, with what is written between them.
        val after = mentions.flatMap { mention ->
            figures.mapNotNull { figure ->
                between(line, mention, figure.range)?.takeIf { it.matches(BESIDE) }?.let { it to figure }
            }
        }

        val named = after.firstOrNull { (gap, _) -> NAMING in gap && gap.isEmpty() }

        val before = figures.firstOrNull { figure ->
            mentions.any { between(line, figure.range, it)?.isBlank() == true }
        }

        return named?.second ?: before ?: after.firstOrNull()?.second
    }

    // What [line] writes between [one] and the [other] after it; null when nothing is, or it does not come after it.
    private fun between(line: String, one: IntRange, other: IntRange): String? =
        if (other.first > one.last + 1) line.substring(one.last + 1, other.first) else null

    private class Line(
        val note: String,
        val text: String,
        val hasFigures: Boolean,
        val heading: String?,
        val figure: Figure?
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

    // What may stand between a word and the figure after it, and what makes the word that figure's name ("spent: 40").
    private val BESIDE = Regex("[^\\p{L}\\p{N}]{1,4}")
    private val NAMING = Regex("[:：=]")
}
