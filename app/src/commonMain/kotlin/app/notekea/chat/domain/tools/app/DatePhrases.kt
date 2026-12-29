package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.TextFolder

/**
 * The day a phrase names ("tomorrow", "next Friday", "in 3 weeks"), counted from today, in English or Spanish; the
 * model gets calendars wrong.
 */
internal object DatePhrases {
    private const val WEEK = 7L
    private val ISO = Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})")

    // At most five digits: further than 99,999 days, weeks, months or years is no day on a calendar.
    private val AHEAD = Regex("\\b(?:in|en|dentro de) (\\d{1,5}) ([a-z]+)")
    private val BACK = Regex("\\b(\\d{1,5}) ([a-z]+) ago|hace (\\d{1,5}) ([a-z]+)")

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
    private val DAY_MONTH = Regex("\\b(\\d{1,2}) (?:de )?([a-z]+)(?:,? (?:de |del )?(\\d{4}))?")
    private val MONTH_DAY = Regex("\\b([a-z]+) (\\d{1,2})(?:st|nd|rd|th)?\\b(?:,? (\\d{4}))?")

    private val NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    // "Mañana" after an article or the like is the morning, a time of the day named beside it: "hoy por la mañana" is
    // today, and "esta mañana" too.
    private val FIXED = listOf(
        "day after tomorrow|pasado manana" to 2L,
        "day before yesterday|anteayer|antier|antes de ayer" to -2L,
        "tomorrow|(?<!\\b(?:la|una|media|esta|misma) )manana" to 1L,
        "yesterday|ayer" to -1L,
        "today|hoy|tonight|this (?:morning|afternoon|evening)|esta (?:misma )?(?:manana|tarde|noche)" to 0L,
        "next week|proxima semana|semana que viene" to WEEK
    ).map { (words, days) -> Regex("\\b(?:$words)\\b") to days }

    /**
     * The day [phrase] names counted from [today]; null when it names none. A full date (2026-12-06) needs no [today].
     */
    fun of(phrase: String, today: CalendarDate?): CalendarDate? {
        val said = TextFolder.fold(phrase)

        return offset(said, today)
            ?: written(said)
            ?: today?.let { counted(said, it) }
    }

    /**
     * The day [of] reads in [phrase], a span with a sign too ("2026-12-26 + 7 days"); null when it says more that
     * counts: "today + 14" is not today.
     */
    fun whole(phrase: String, today: CalendarDate?): CalendarDate? {
        val said = SIGNED.replace(TextFolder.fold(phrase)) { found ->
            val (day, sign, span) = found.destructured
            "$span ${if (sign == "+") AFTER else BEFORE} $day"
        }

        return of(said, today).takeUnless { COUNTING.containsMatchIn(countedIn(said, today)) }
    }

    // The week of a day read is read too: what counts from it is what is left.
    private fun countedIn(phrase: String, today: CalendarDate?): String = WEEK_OF.replace(unreadOf(phrase, today), READ)

    /** The week of [day], which [phrase] names, when it says the whole of it: "the week of 2026-12-09". */
    fun weekOf(phrase: String, day: CalendarDate, today: CalendarDate?): ClosedRange<CalendarDate>? =
        weekAround(day).takeIf { WEEK_OF.containsMatchIn(unreadOf(phrase, today)) }

    private fun weekAround(day: CalendarDate): ClosedRange<CalendarDate> {
        val monday = day.plusDays(1L - day.dayOfWeek)
        return monday..monday.plusDays(WEEK - 1)
    }

    /** Whether [phrase] counts from the day it names by a span not read: "five weeks after yesterday". */
    fun isCountedOn(phrase: String, today: CalendarDate?): Boolean = SPAN.containsMatchIn(countedIn(phrase, today))

    /** What of [phrase], folded, names no day by itself; each part that does is written [READ]. */
    fun unreadOf(phrase: String, today: CalendarDate?): String {
        val said = TextFolder.fold(phrase)
        val counted = if (offset(said, today) == null) said else OFFSET.replaceFirst(said, "$READ ")

        val dated = listOf(DAY_MONTH, MONTH_DAY).fold(ISO.replace(counted, READ)) { left, pattern ->
            pattern.replace(left) { if (monthsOf(it.value).isEmpty()) it.value else READ }
        }

        val spanned = PERIOD.replace(dated, READ_PERIOD)

        val named = (listOf(AHEAD, BACK, THIS_YEAR, WEEKDAY) + FIXED.map { it.first }).fold(spanned) { left, pattern ->
            pattern.replace(left, READ)
        }

        return if (isEnd(said)) END_UNIT.replace(named, READ) else named
    }

    /** [unreadOf] of [phrase] without the number of one of [days] said as a day: "el lunes 8", "Monday the 8th". */
    fun restOf(phrase: String, days: List<CalendarDate>, today: CalendarDate?): String =
        DAY_NUMBER.replace(unreadOf(phrase, today)) { said ->
            val (beside, ordinal) = said.destructured
            val number = beside.ifEmpty { ordinal }.toInt()
            if (days.any { it.day == number }) READ else said.value
        }

    /**
     * The days [phrase] can mean, none when it names none: the one [of] reads; the whole week, month or year to come
     * when it says no other; and of a weekday alone the last one too, as "Friday's meeting" may be over.
     */
    fun spansOf(phrase: String, today: CalendarDate?): List<ClosedRange<CalendarDate>> {
        val day = of(phrase, today) ?: return emptyList()
        val said = TextFolder.fold(phrase)
        if (today == null || offset(said, today) != null || written(said) != null) return listOf(day..day)

        val isWeekdayAlone = told(said, today) == null && !NEXT.containsMatchIn(said)
        val last = day.plusDays(-WEEK)
        return if (isWeekdayAlone) listOf(last..last, day..day) else listOf(periodOf(said, day, today) ?: day..day)
    }

    // "Next week" is read as the day a week on, "next month" and "next year" as this day of them: a period named by
    // itself is any of its days.
    private fun periodOf(said: String, day: CalendarDate, today: CalendarDate): ClosedRange<CalendarDate>? = when {
        NEXT_WEEK.any { it in said } && day == today.plusDays(WEEK) -> {
            weekAround(day)
        }

        NEXT_MONTH.any { it in said } && day == today.plusMonths(1) -> {
            day.copy(day = 1)..day.copy(day = CalendarDate.lengthOfMonth(day.year, day.month))
        }

        NEXT_YEAR.any { it in said } && day == today.plusMonths(CalendarDate.MONTHS.toLong()) -> {
            CalendarDate(day.year, 1, 1)..CalendarDate(day.year, CalendarDate.MONTHS, LAST_DAY_OF_YEAR)
        }

        else -> {
            null
        }
    }

    private fun counted(said: String, today: CalendarDate): CalendarDate? = told(said, today)
        ?: weekdayIn(said).takeIf { it >= 0 }?.let { coming(it + 1, today) }

    // The weekday [said] names, Monday as 0; -1 for none.
    private fun weekdayIn(said: String): Int = WEEKDAYS.indexOfFirst { names -> names.any { it in said } }

    // The day [said] tells by more than a weekday alone.
    private fun told(said: String, today: CalendarDate): CalendarDate? {
        val fixed = FIXED.firstOrNull { (words, _) -> words.containsMatchIn(said) }

        val weekday = weekdayIn(said)
        val day = named(said, today)

        // A weekday named is the day, and a word that names another day beside it is not: "el viernes por la
        // mañana" is Friday morning, never tomorrow; "mañana miércoles" is tomorrow, a Wednesday.
        val fixedDay = fixed
            ?.let { today.plusDays(it.second) }
            ?.takeIf {
                weekday < 0 || it.dayOfWeek == weekday + 1
            }

        return day
            ?: inWeek(
                said,
                weekday + 1,
                today
            )
            ?: ended(said, today)
            ?: moved(said, today)
            ?: fixedDay
    }

    // The months [text] names by their word, in English or Spanish ("the december session"), January as 1.
    fun monthsOf(text: String): Set<Int> {
        val words = TextFolder.words(text, withDigits = false).toSet()

        return MONTHS
            .indices
            .filter { index ->
                MONTHS[index].any {
                    it in words
                }
            }.map {
                it + 1
            }.toSet()
    }

    /** [date] as `2026-11-20 (Friday)`. */
    fun written(date: CalendarDate): String = "${date.iso} (${NAMES[date.dayOfWeek - 1]})"

    // A span before or after a day: "una semana antes de 2026-04-03" is a week before it, not the written day taken
    // alone, and "two weeks from today" is not today.
    private fun offset(said: String, today: CalendarDate?): CalendarDate? {
        val found = OFFSET.find(said) ?: return null
        val rest = said.substring(found.range.last + 1)
        val from = written(rest) ?: written(said) ?: today?.let { counted(rest, it) } ?: return null
        val span = found.groupValues
        val count = span[1].toLongOrNull() ?: COUNTS[span[1]] ?: 1L
        val isBefore = span[3].startsWith("before") || span[3].startsWith("antes")

        return shifted(
            from,
            if (isBefore) -count else count,
            span[2]
        )
    }

    private fun written(said: String): CalendarDate? = ISO.find(said)?.let { match ->
        CalendarDate(
            year = match.groupValues[1].toInt(),
            month = match.groupValues[2].toInt(),
            day = match.groupValues[3].toInt()
        ).takeIf { it.isValid }
    }

    // A day and a month's name ("el 15 de noviembre"), in this year when none is written.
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

            CalendarDate(
                year = year.toIntOrNull() ?: today.year,
                month = index + 1,
                day = day.toInt()
            ).takeIf { it.isValid }
        }
    }

    // "in 3 weeks", "hace 2 meses", "next month".
    private fun moved(said: String, today: CalendarDate): CalendarDate? {
        val ahead = AHEAD.find(said)?.groupValues

        val back = BACK
            .find(said)
            ?.groupValues
            ?.filter { it.isNotEmpty() }

        val isNextMonth = NEXT_MONTH.any { it in said }
        val isNextYear = NEXT_YEAR.any { it in said }

        return when {
            ahead != null -> {
                shifted(
                    today,
                    ahead[1].toLong(),
                    ahead[2]
                )
            }

            back != null -> {
                shifted(
                    today,
                    -back[1].toLong(),
                    back[2]
                )
            }

            isNextMonth -> {
                today.plusMonths(1)
            }

            isNextYear -> {
                today.plusMonths(CalendarDate.MONTHS.toLong())
            }

            else -> {
                null
            }
        }
    }

    private fun shifted(today: CalendarDate, count: Long, unit: String): CalendarDate? = when {
        unit.startsWith("day") || unit.startsWith("dia") -> {
            today.plusDays(count)
        }

        unit.startsWith("week") || unit.startsWith("semana") -> {
            today.plusDays(count * CalendarDate.DAYS_IN_WEEK)
        }

        unit.startsWith("month") || unit.startsWith("mes") -> {
            today.plusMonths(count)
        }

        unit.startsWith("year") || unit.startsWith("ano") -> {
            today.plusMonths(count * CalendarDate.MONTHS)
        }

        else -> {
            null
        }
    }

    // A weekday of next week, or the last one gone. [weekday] is 1 for Monday, 0 for none.
    private fun inWeek(said: String, weekday: Int, today: CalendarDate): CalendarDate? {
        if (weekday < 1) return null

        val isNextWeek = NEXT_WEEK.any {
            it in said
        }

        val isLast = LAST.containsMatchIn(said)

        return when {
            isNextWeek -> {
                val monday = today.plusDays(1L - today.dayOfWeek + WEEK)
                monday.plusDays(weekday - 1L)
            }

            isLast -> {
                val back = (today.dayOfWeek - weekday).mod(CalendarDate.DAYS_IN_WEEK)
                today.plusDays(-(if (back == 0) WEEK else back.toLong()))
            }

            else -> {
                null
            }
        }
    }

    // "end of next month" is the last day of next month, not this day of it.
    private fun ended(said: String, today: CalendarDate): CalendarDate? {
        val isYear = "year" in said || " ano" in said
        val isMonth = "month" in said || "mes" in said
        val isNext = NEXT.containsMatchIn(said)

        val ahead = when {
            !isNext -> 0L
            isYear -> CalendarDate.MONTHS.toLong()
            else -> 1L
        }

        val base = today.plusMonths(ahead)

        return when {
            !isEnd(said) -> {
                null
            }

            isYear -> {
                base.copy(month = CalendarDate.MONTHS, day = LAST_DAY_OF_YEAR)
            }

            isMonth -> {
                base.copy(
                    day = CalendarDate.lengthOfMonth(base.year, base.month)
                )
            }

            else -> {
                null
            }
        }
    }

    private fun isEnd(said: String): Boolean =
        "end of" in said || "fin de" in said || "final de" in said

    // The next day that is [weekday] (1 for Monday), never today itself.
    private fun coming(weekday: Int, today: CalendarDate): CalendarDate {
        val ahead = (weekday - today.dayOfWeek).mod(CalendarDate.DAYS_IN_WEEK)
        val days = if (ahead == 0) WEEK else ahead.toLong()
        return today.plusDays(days)
    }

    private const val LAST_DAY_OF_YEAR = 31

    private val NEXT_WEEK = listOf("next week", "proxima semana", "semana que viene")
    private val NEXT_MONTH = listOf("next month", "proximo mes", "mes que viene")
    private val NEXT_YEAR = listOf("next year", "proximo ano", "ano que viene")

    // "Half past three" and "pasado mañana" name no day gone.
    private val LAST = Regex(
        "\\b(?:last|previous|anterior|pasado(?! manana)|past (?:${WEEKDAYS.flatten().joinToString("|")}))\\b"
    )

    private val NEXT = Regex("\\b(next|proximo|que viene)\\b")

    private const val UNIT = "days?|weeks?|months?|years?|dias?|semanas?|mes|meses|anos?"
    private const val BEFORE = "before"
    private const val AFTER = "after"
    private const val SIDE = "$BEFORE|$AFTER|from|antes|despues|desde"
    private val OFFSET = Regex("\\b(\\d{1,5}|an?|one|two|three|un|una|dos|tres)\\s+($UNIT)\\s+($SIDE)\\b")

    // A span added to a day or taken from it, as a sum is written, with nothing after it.
    private val SIGNED = Regex("^\\s*(\\S.*?)\\s*([+-])\\s*(\\d{1,5}\\s+(?:$UNIT))\\s*$")

    /** What stands for a part read, in [unreadOf]; [READ_PERIOD] for a month or a year to come. */
    private const val READ = "§"
    private const val READ_PERIOD = "¤"

    private val PERIOD = Regex("\\b(?:${(NEXT_MONTH + NEXT_YEAR).joinToString("|")})\\b")
    private val THIS_YEAR = Regex("\\b(?:this year|este ano)\\b")
    private val WEEKDAY = Regex("\\b(?:${WEEKDAYS.flatten().joinToString("|")})\\b")
    private val END_UNIT = Regex("\\b(?:month|year|mes|ano)\\b")

    // The number of a day beside it, or said as only a day is; "§ 9:00" and "§ 9 pm" are hours.
    private val DAY_NUMBER = Regex(
        "(?:(?:$READ,?|\\b(?:el|the|dia|day))\\s+(\\d{1,2})(?:st|nd|rd|th)?|\\b(\\d{1,2})(?:st|nd|rd|th))\\b" +
            "(?![:.]\\d|${TimeOfDay.HALF})"
    )

    // A span on a day read, itself not read: "five weeks after §", "la semana antes del §".
    private val SPAN = Regex("\\b(?:$UNIT)\\s+(?:$SIDE)\\s+(?:(?:de|del|el|la|the)\\s+)*$READ")

    private val WEEK_OF = Regex("\\b(?:week|semana)\\s+(?:of|de|del)\\s+(?:(?:the|el|la)\\s+)?$READ")

    // What counts from a day and was not read: a span ("four weeks", but no "el dia" of the day beside it), a word
    // that counts from another after something else ("a fortnight from"), a sign ("+ 14"), a day of a month or a year
    // to come, read as this very day of it ("the 5th of next month").
    private val COUNTING = Regex(
        "\\b(?:days|dias|weeks?|semanas?|months?|mes|meses|years?|anos?)\\b|\\b(?:day|dia)\\b(?! (?:de )?$READ)|" +
            "\\S\\s+(?:from|after|before|desde|despues|antes)\\b|$READ\\s*[+-]\\s*\\d|" +
            "[\\d$READ].*$READ_PERIOD|$READ_PERIOD.*[\\d$READ]"
    )

    private val COUNTS = mapOf(
        "two" to 2L,
        "dos" to 2L,
        "three" to 3L,
        "tres" to 3L
    )
}
