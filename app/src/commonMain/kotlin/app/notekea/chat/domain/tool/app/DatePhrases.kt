package app.notekea.chat.domain.tool.app

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.TextFolder
import kotlin.math.abs

/**
 * The day a phrase names, counted from today by the app: "tomorrow", "next Friday", "in 3 weeks", "end of month",
 * in English or Spanish. The model gets weekdays and month lengths wrong; the calendar does not.
 */
internal object DatePhrases {
    private const val WEEK = 7L
    private val ISO = Regex(pattern = "(\\d{4})-(\\d{1,2})-(\\d{1,2})")
    private val WORDS = Regex(pattern = "\\p{L}+")

    // At most five digits: further than 99,999 days, weeks, months or years is no day on a calendar.
    private val AHEAD = Regex(pattern = "(?:in|en|dentro de) (\\d{1,5}) ([a-z]+)")
    private val BACK = Regex(pattern = "\\b(\\d{1,5}) ([a-z]+) ago|hace (\\d{1,5}) ([a-z]+)")

    private val WEEKDAYS = listOf(
        listOf("monday", "lunes"),
        listOf("tuesday", "martes"),
        listOf("wednesday", "miercoles"),
        listOf("thursday", "jueves"),
        listOf("friday", "viernes"),
        listOf("saturday", "sabado"),
        listOf("sunday", "domingo")
    )

    private val MONTHS = listOf(
        listOf("january", "enero"),
        listOf("february", "febrero"),
        listOf("march", "marzo"),
        listOf("april", "abril"),
        listOf("may", "mayo"),
        listOf("june", "junio"),
        listOf("july", "julio"),
        listOf("august", "agosto"),
        listOf("september", "septiembre", "setiembre"),
        listOf("october", "octubre"),
        listOf("november", "noviembre"),
        listOf("december", "diciembre")
    )

    // "15 de noviembre", "15 November 2027", "November 15th".
    private val DAY_MONTH =
        Regex(pattern = "\\b(\\d{1,2}) (?:de )?([a-z]+)(?:,? (?:de |del )?(\\d{4}))?")
    private val MONTH_DAY =
        Regex(pattern = "\\b([a-z]+) (\\d{1,2})(?:st|nd|rd|th)?\\b(?:,? (\\d{4}))?")

    // The words of a period or of dates as such, folded: what "of" reads names one day, these a stretch of them.
    private val PERIODS = setOf(
        "week", "weeks", "weekend", "month", "months", "year", "years", "quarter", "date", "dates", "dated",
        "due", "deadline", "deadlines", "overdue", "late", "soon", "upcoming", "next", "tonight", "semana",
        "semanas", "finde", "mes", "meses", "ano", "anos", "trimestre", "fecha", "fechas", "plazo", "plazos",
        "pronto", "daily", "weekly", "monthly", "yearly", "diario", "diaria", "semanal", "mensual", "anual",
        "noon", "mediodia", "midnight", "medianoche"
    )
    private val PERIOD_STARTS = listOf("vence", "vencid", "atrasad", "proxim")

    // A day by its word alone: today, tomorrow, a weekday; the parts of a day too.
    private val DAYS = setOf(
        "today", "tomorrow", "yesterday", "hoy", "manana", "ayer", "dia", "dias", "day", "days", "morning",
        "afternoon", "evening", "tarde", "noche"
    ) + WEEKDAYS.flatten()

    private const val MAY = "may"

    // "May" is a month beside a day's number only ("May 3", "3 may"); alone it is "may I".
    private val MAY_DATED = Regex(pattern = "\\bmay \\d{1,2}\\b|\\b\\d{1,2} (?:de )?may\\b")

    // A date written in numbers, a year, or a count of days or weeks ahead or back.
    private val NUMBERED = listOf(
        ISO,
        Regex(pattern = "\\b\\d{1,2}/\\d{1,2}(?:/\\d{2,4})?\\b"),
        Regex(pattern = "\\b(?:19|20)\\d{2}\\b"),
        AHEAD,
        BACK,
        Regex(pattern = "\\b\\d{1,2}(?::\\d{2})? ?(?:am|pm)\\b|\\ba las \\d{1,2}\\b"),
        Regex(pattern = "\\bel \\d{1,2}\\b|\\b\\d{1,2}(?:st|nd|rd|th)\\b")
    )

    private val NAMES =
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    private val FIXED = listOf(
        listOf("day after tomorrow", "pasado manana") to 2L,
        listOf("tomorrow", "manana") to 1L,
        listOf("yesterday", "ayer") to -1L,
        listOf("today", "hoy") to 0L,
        listOf("next week", "proxima semana", "semana que viene") to WEEK
    )

    /**
     * The day [phrase] names, counted from [today]; null when it names none this reads. A day written whole
     * (2026-12-06) is read with no [today].
     */
    fun of(phrase: String, today: CalendarDate?): CalendarDate? {
        val said = TextFolder.fold(text = phrase)

        return offset(said = said)
            ?: written(said = said)
            ?: today?.let { counted(said = said, today = it) }
    }

    private fun counted(said: String, today: CalendarDate): CalendarDate? {
        val fixed = FIXED.firstOrNull { (words, _) ->
            words.any {
                it in said
            }
        }

        val weekday = WEEKDAYS.indexOfFirst { names ->
            names.any {
                it in said
            }
        }

        val day = named(said = said, today = today)

        // A weekday named is the day, and a word that names another day beside it is not: "el viernes por la
        // mañana" is Friday morning, never tomorrow; "mañana miércoles" is tomorrow, a Wednesday.
        val fixedDay = fixed
            ?.let { today.plusDays(days = it.second) }
            ?.takeIf {
                weekday < 0 || it.dayOfWeek == weekday + 1
            }

        return day
            ?: inWeek(
                said = said,
                weekday = weekday + 1,
                today = today
            )
            ?: ended(said = said, today = today)
            ?: moved(said = said, today = today)
            ?: fixedDay
            ?: weekday.takeIf { it >= 0 }?.let {
                coming(
                    weekday = it + 1,
                    today = today
                )
            }
    }

    // The months [text] names by their word, in English or Spanish ("the december session"), January as 1.
    fun monthsOf(text: String): Set<Int> {
        val words = WORDS
            .findAll(input = TextFolder.fold(text = text))
            .map { it.value }
            .toSet()

        return MONTHS
            .indices
            .filter { index ->
                MONTHS[index].any {
                    it in words
                }
            }
            .map {
                it + 1
            }
            .toSet()
    }

    /**
     * Whether [text] names a day, a period or dates at all ("next week", "en diciembre", "con fecha", "2027"), by
     * its whole words: "q tareas tengo pendientes?" names none, and asks for every open task; "player" holds no
     * "ayer", and "may I" names no May.
     */
    fun isTimeNamed(text: String): Boolean {
        val said = TextFolder.fold(text = text)

        val words = WORDS
            .findAll(input = said)
            .map { it.value }
            .toSet()

        val isWord = words.any { word ->
            word in PERIODS ||
                word in DAYS ||
                PERIOD_STARTS.any { word.startsWith(prefix = it) }
        }

        val isMonth = MONTHS.flatten().any { it != MAY && it in words } ||
            MAY_DATED.containsMatchIn(input = said)

        val isWritten = NUMBERED.any { it.containsMatchIn(input = said) }

        return isWord ||
            isMonth ||
            isWritten
    }

    /** [date] as `2026-11-20 (Friday)`. */
    fun written(date: CalendarDate): String = "${date.iso} (${NAMES[date.dayOfWeek - 1]})"

    // A span before or after a written day: "una semana antes de 2026-04-03" was answered 2026-04-03 itself (the
    // loop's eighth run), as a written day was taken alone.
    private fun offset(said: String): CalendarDate? {
        val from = written(said = said) ?: return null
        val span = OFFSET.find(input = said)?.groupValues ?: return null
        val count = span[1].toLongOrNull() ?: COUNTS[span[1]] ?: 1L
        val isBefore = span[3].startsWith(prefix = "before") || span[3].startsWith(prefix = "antes")

        return shifted(
            today = from,
            count = if (isBefore) -count else count,
            unit = span[2]
        )
    }

    private fun written(said: String): CalendarDate? = ISO.find(input = said)?.let { match ->
        CalendarDate(
            year = match.groupValues[1].toInt(),
            month = match.groupValues[2].toInt(),
            day = match.groupValues[3].toInt()
        ).takeIf { it.isValid }
    }

    // A day and a month's name, the nearest one to today when no year is written: said in December, "before march 1" is
    // next year's, and a task was due nine months ago (practice 10, 2026-12-15).
    private fun named(said: String, today: CalendarDate): CalendarDate? {
        val dayFirst = DAY_MONTH
            .findAll(input = said)
            .map { it.groupValues }
            .map { Triple(it[1], it[2], it[3]) }

        val monthFirst = MONTH_DAY
            .findAll(input = said)
            .map { it.groupValues }
            .map { Triple(it[2], it[1], it[3]) }

        return (dayFirst + monthFirst).firstNotNullOfOrNull { (day, month, year) ->
            val index = MONTHS.indexOfFirst {
                month in it
            }

            if (index < 0) return@firstNotNullOfOrNull null

            val years = year.toIntOrNull()?.let { listOf(it) }
                ?: listOf(today.year, today.year + 1, today.year - 1)

            years
                .map {
                    CalendarDate(
                        year = it,
                        month = index + 1,
                        day = day.toInt()
                    )
                }
                .filter { it.isValid }
                .minByOrNull { abs(it.epochDay - today.epochDay) }
        }
    }

    // "in 3 weeks", "hace 2 meses", "next month".
    private fun moved(said: String, today: CalendarDate): CalendarDate? {
        val ahead = AHEAD.find(input = said)?.groupValues

        val back = BACK
            .find(input = said)
            ?.groupValues
            ?.filter { it.isNotEmpty() }

        val isNextMonth =
            "next month" in said ||
                "proximo mes" in said ||
                "mes que viene" in said

        val isNextYear =
            "next year" in said ||
                "proximo ano" in said ||
                "ano que viene" in said

        return when {
            ahead != null -> {
                shifted(
                    today = today,
                    count = ahead[1].toLong(),
                    unit = ahead[2]
                )
            }

            back != null -> {
                shifted(
                    today = today,
                    count = -back[1].toLong(),
                    unit = back[2]
                )
            }

            isNextMonth -> {
                today.plusMonths(months = 1)
            }

            isNextYear -> {
                today.plusMonths(months = CalendarDate.MONTHS.toLong())
            }

            else -> {
                null
            }
        }
    }

    private fun shifted(today: CalendarDate, count: Long, unit: String): CalendarDate? = when {
        unit.startsWith(prefix = "day") || unit.startsWith(prefix = "dia") -> {
            today.plusDays(days = count)
        }

        unit.startsWith(prefix = "week") || unit.startsWith(prefix = "semana") -> {
            today.plusDays(days = count * CalendarDate.DAYS_IN_WEEK)
        }

        unit.startsWith(prefix = "month") || unit.startsWith(prefix = "mes") -> {
            today.plusMonths(months = count)
        }

        unit.startsWith(prefix = "year") || unit.startsWith(prefix = "ano") -> {
            today.plusMonths(months = count * CalendarDate.MONTHS)
        }

        else -> {
            null
        }
    }

    // A weekday of next week, or the last one gone: "friday next week" was the day a week on, and "last friday"
    // the coming one (T11). [weekday] is 1 for Monday, 0 for none.
    private fun inWeek(said: String, weekday: Int, today: CalendarDate): CalendarDate? {
        if (weekday < 1) return null

        val isNextWeek = NEXT_WEEK.any {
            it in said
        }

        val isLast = LAST.containsMatchIn(input = said)

        return when {
            isNextWeek -> {
                val monday = today.plusDays(days = 1L - today.dayOfWeek + WEEK)
                monday.plusDays(days = weekday - 1L)
            }

            isLast -> {
                val back = (today.dayOfWeek - weekday).mod(other = CalendarDate.DAYS_IN_WEEK)
                today.plusDays(days = -(if (back == 0) WEEK else back.toLong()))
            }

            else -> {
                null
            }
        }
    }

    // "end of next month" is the last day of next month, not this day of it (T11).
    private fun ended(said: String, today: CalendarDate): CalendarDate? {
        val isEnd =
            "end of" in said ||
                "fin de" in said ||
                "final de" in said

        val isYear = "year" in said || " ano" in said
        val isMonth = "month" in said || "mes" in said
        val isNext = NEXT.containsMatchIn(input = said)

        val ahead = when {
            !isNext -> 0L
            isYear -> CalendarDate.MONTHS.toLong()
            else -> 1L
        }

        val base = today.plusMonths(months = ahead)

        return when {
            !isEnd -> {
                null
            }

            isYear -> {
                base.copy(month = CalendarDate.MONTHS, day = LAST_DAY_OF_YEAR)
            }

            isMonth -> {
                base.copy(
                    day = CalendarDate.lengthOfMonth(year = base.year, month = base.month)
                )
            }

            else -> {
                null
            }
        }
    }

    // The next day that is [weekday] (1 for Monday), never today itself.
    private fun coming(weekday: Int, today: CalendarDate): CalendarDate {
        val ahead = (weekday - today.dayOfWeek).mod(other = CalendarDate.DAYS_IN_WEEK)
        val days = if (ahead == 0) WEEK else ahead.toLong()
        return today.plusDays(days = days)
    }

    private const val LAST_DAY_OF_YEAR = 31

    private val NEXT_WEEK = listOf("next week", "proxima semana", "semana que viene")
    private val LAST = Regex(pattern = "\\b(last|past|previous|pasado|anterior)\\b")
    private val NEXT = Regex(pattern = "\\b(next|proximo|que viene)\\b")

    private val OFFSET = Regex(
        pattern = "(\\d+|an?|one|two|three|un|una|dos|tres)\\s+(days?|weeks?|months?|dias?|semanas?|mes|meses)" +
            "\\s+(before|after|antes|despues)"
    )

    private val COUNTS = mapOf(
        "two" to 2L,
        "dos" to 2L,
        "three" to 3L,
        "tres" to 3L
    )
}
