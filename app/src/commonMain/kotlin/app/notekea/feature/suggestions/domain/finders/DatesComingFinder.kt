package app.notekea.feature.suggestions.domain.finders

import app.notekea.core.common.lineRangeOf
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.VaultLook

internal class DatesComingFinder {
    fun of(look: VaultLook): List<Suggestion.DateComing> {
        val last = look.today.plusDays(MONTH_DAYS)

        return look
            .written
            .filter {
                look.dayOf(it.file.path) == null
            }.flatMap { note ->
                val path = note.file.path
                val body = look.texts[path]?.body.orEmpty()

                datedLines(body = body)
                    .filter { (_, date) ->
                        date > look.today && date <= last
                    }.distinctBy { (_, date) -> date }
                    .map { (line, date) ->
                        Suggestion.DateComing(
                            path,
                            line.number,
                            line.words,
                            date,
                            body.lineRangeOf(line.number)
                        )
                    }
            }
    }

    private fun datedLines(body: String): List<Pair<WrittenLine, CalendarDate>> {
        val fences = FenceTracker()
        val found = mutableListOf<Pair<WrittenLine, CalendarDate>>()

        body.lines().forEachIndexed { index, text ->
            val trimmed = text.trim()
            val isCode = fences.read(text)
            val isLeftOut = isCode || LineMarks.of(text).isTask
            if (isLeftOut) return@forEachIndexed

            val line = WrittenLine(index + 1, trimmed.take(MOST_WORDS))

            datesIn(text = MarkdownPatterns.proseOf(text)).forEach { found += line to it }
        }

        return found
    }

    private fun datesIn(text: String): List<CalendarDate> {
        val iso = CalendarDate.ISO_DAY_ALONE.findAll(input = text).mapNotNull { CalendarDate.ofIso(it.value) }
        val slashed = SLASHED.findAll(input = text).mapNotNull { slashedDate(it) }
        return (iso + slashed).toList()
    }

    private fun slashedDate(match: MatchResult): CalendarDate? {
        val (first, second, year) = match.destructured.toList().map { it.toInt() }

        val date = when {
            first > MONTHS && second <= MONTHS -> {
                CalendarDate(year, second, first)
            }

            second > MONTHS && first <= MONTHS -> {
                CalendarDate(year, first, second)
            }

            else -> {
                null
            }
        }

        return date?.takeIf { it.isValid }
    }

    private data class WrittenLine(val number: Int, val words: String)

    private companion object {
        const val MONTH_DAYS = 30L
        const val MONTHS = 12
        const val MOST_WORDS = 140
        val SLASHED = Regex("(?<![\\d/])(\\d{1,2})/(\\d{1,2})/(\\d{4})(?![\\d/])")
    }
}
