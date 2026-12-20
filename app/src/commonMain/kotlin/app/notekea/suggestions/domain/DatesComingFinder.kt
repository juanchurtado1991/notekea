package app.notekea.suggestions.domain

import app.notekea.core.domain.lineRangeOf
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.templates.DailyNotes

/**
 * Dates written in the person's notes that come after today and within a month: `2027-10-31`, or `31/10/2027` when
 * the day or the month can only be one of them (`05/06/2027` could be either). A daily note's, a task's (the Tasks
 * tab has those), and one in code, a link or an address are left out. One suggestion a date of a note.
 */
internal class DatesComingFinder {
    private val dailyNotes = DailyNotes()

    fun of(look: VaultLook): List<Suggestion.DateComing> {
        val last = look.today.plusDays(days = MONTH_DAYS)

        return look
            .written
            .filter {
                dailyNotes.dateOf(path = it.file.path, settings = look.daily) == null
            }
            .flatMap { note ->
                val path = note.file.path
                val body = look.texts[path]?.body.orEmpty()

                datedLines(body = body)
                    .filter { (_, date) ->
                        date > look.today && date <= last
                    }
                    .distinctBy { (_, date) -> date }
                    .map { (line, date) ->
                        Suggestion.DateComing(
                            path = path,
                            line = line.number,
                            words = line.words,
                            date = date,
                            place = body.lineRangeOf(number = line.number)
                        )
                    }
            }
    }

    // Each date of the text's prose lines, with its line.
    private fun datedLines(body: String): List<Pair<WrittenLine, CalendarDate>> {
        var isCode = false
        val found = mutableListOf<Pair<WrittenLine, CalendarDate>>()

        body.lines().forEachIndexed { index, text ->
            val trimmed = text.trim()
            if (trimmed.startsWith(prefix = FENCE)) isCode = !isCode
            val isLeftOut = isCode || TASK.containsMatchIn(input = text)
            if (isLeftOut) return@forEachIndexed

            val line = WrittenLine(
                number = index + 1,
                words = trimmed.take(n = MOST_WORDS)
            )

            datesIn(text = text.replace(regex = NOT_PROSE, replacement = "")).forEach {
                found += line to it
            }
        }

        return found
    }

    private fun datesIn(text: String): List<CalendarDate> {
        val iso = ISO.findAll(input = text).mapNotNull { CalendarDate.ofIso(text = it.value) }
        val slashed = SLASHED.findAll(input = text).mapNotNull { slashedDate(match = it) }
        return (iso + slashed).toList()
    }

    // Day and month told apart only when one of them is past 12.
    private fun slashedDate(match: MatchResult): CalendarDate? {
        val (first, second, year) = match.destructured.toList().map { it.toInt() }

        val date = when {
            first > MONTHS && second <= MONTHS -> {
                CalendarDate(year = year, month = second, day = first)
            }

            second > MONTHS && first <= MONTHS -> {
                CalendarDate(year = year, month = first, day = second)
            }

            else -> {
                null
            }
        }

        return date?.takeIf { it.isValid }
    }

    private data class WrittenLine(
        val number: Int,
        val words: String
    )

    private companion object {
        const val MONTH_DAYS = 30L
        const val MONTHS = 12
        const val MOST_WORDS = 140
        const val FENCE = "```"
        val ISO = Regex(pattern = "(?<![\\d-])\\d{4}-\\d{2}-\\d{2}(?![\\d-])")
        val SLASHED = Regex(pattern = "(?<![\\d/])(\\d{1,2})/(\\d{1,2})/(\\d{4})(?![\\d/])")
        val TASK = Regex(pattern = "^\\s*[-*+] \\[.]")

        // Inline code, a wiki link, a Markdown link's target and a web address: no day the person wrote of.
        val NOT_PROSE = Regex(pattern = "`[^`]*`|\\[\\[[^\\]]*]]|]\\([^)]*\\)|\\S+://\\S+")
    }
}
