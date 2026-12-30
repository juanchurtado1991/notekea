package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.figures.Figure
import app.notekea.core.common.figures.FigureReader
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.files.TextFolder

internal object WrittenFigures {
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

        val others = vault.filterNot { text -> words.all { it in text } }

        return "count: \"$word\" is written on ${figures.ifEmpty { lines }.size} lines in $place:\n" +
            listed(figures.ifEmpty { lines }) +
            total +
            partsOf(figures, TextFolder.words(task, MIN_TASK_WORD) - words.toSet(), others) +
            unreadOf(lines, word)
    }

    private fun listed(lines: List<Line>): String {
        val shown = lines.take(MOST_LINES).joinToString("\n") { line ->
            val under = line.heading?.let { ", under \"$it\"" }.orEmpty()
            "- ${line.note}$under: ${line.text}"
        }

        val left = lines.size - MOST_LINES
        return if (left > 0) "$shown\n(and $left more)" else shown
    }

    private fun unreadOf(lines: List<Line>, word: String): String {
        val (added, others) = lines.partition { it.figure != null }
        val unread = others.filter { it.hasFigures }
        if (added.isEmpty() || unread.isEmpty()) return ""

        return "\nNot added, as their figure is not beside \"$word\":\n${listed(unread)}"
    }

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

    // Prefers the figure the word names, then the one just before it, then just after: "Homework 1 (10 points)" gives
    // 10.
    private fun figureOf(line: String, word: String, figures: List<Figure>): Figure? {
        val mentions = Regex("${Regex.escape(word)}\\w*").findAll(line).map { it.range }.toList()

        val after = mentions.flatMap { mention ->
            figures.mapNotNull { figure ->
                between(line, mention, figure.range)?.takeIf { it.matches(BESIDE) }?.let { it to figure }
            }
        }

        val named = after.firstOrNull { (gap, _) -> NAMING in gap }

        val before = figures.firstOrNull { figure ->
            mentions.any { between(line, figure.range, it)?.isBlank() == true }
        }

        return named?.second ?: before ?: after.firstOrNull()?.second
    }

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

    private const val COMMON_SHARE = 4
    private const val FEW_NOTES = 3
    private const val MOST_LINES = 40
    private const val MOST_PARTS = 4
    private const val LINE_CHARS = 160

    private val BESIDE = Regex("[^\\p{L}\\p{N}]{1,4}")
    private val NAMING = Regex("[:：=]")
}
