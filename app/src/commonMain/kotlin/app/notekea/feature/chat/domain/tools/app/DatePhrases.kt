package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.WholeWord
import app.notekea.core.common.text.composed
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.CalendarNames
import app.notekea.core.common.time.calendarNamesOf
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.feature.chat.domain.language.ReplyLanguage

/** Weekdays and months are read in the app's languages and the turn's; what places a day, in the app's. */
internal class DatePhrases private constructor(private val turnTag: String) {
    private val translated = namesOf(PLACED)
    private val own = (translated + namesOf(listOf(turnTag))).distinct()
    private val all = own + CalendarNames.ENGLISH

    private val months = List(CalendarDate.MONTHS) { index -> all.map { it.months[index].lowercase() }.distinct() }

    private val placed = weekdaysOf(translated + CalendarNames.ENGLISH)
    private val weekdays = weekdaysOf(all)

    // "5. Mai" is a day; "in version 5. May I" is not.
    private val dayMonth = own.flatMap { it.months }.distinct().joinToString("|") { TextFolder.fold(it) }.let { names ->
        Regex("\\b(\\d{1,2})(?: |\\. (?=(?:$names)\\b))(?:de )?([a-z]+)(?:,? (?:de |del )?(\\d{4}))?")
    }

    fun of(phrase: String, today: CalendarDate?): CalendarDate? {
        val said = TextFolder.fold(phrase)

        return offset(said, today)
            ?: isoIn(said)
            ?: today?.let { counted(said, it) }
    }

    fun whole(phrase: String, today: CalendarDate?): CalendarDate? {
        val said = SIGNED.replace(TextFolder.fold(phrase)) { found ->
            val (day, sign, span) = found.destructured
            "$span ${if (sign == "+") AFTER else BEFORE} $day"
        }

        return of(said, today)
            .takeUnless { COUNTING.containsMatchIn(countedIn(said, today)) || isPlacedUnread(said, today) }
    }

    // "Letzten Freitag" is not the coming one, and what places a day is read in the app's languages only.
    private fun isPlacedUnread(said: String, today: CalendarDate?): Boolean {
        val isWeekdayAlone =
            isoIn(said) == null && today != null && told(said, today) == null
        val isReadWhole = placed.any { it.containsMatchIn(said) } || turnTag in PLACED
        return isWeekdayAlone && !isReadWhole && LETTER.containsMatchIn(unreadOf(said, today))
    }

    private fun countedIn(phrase: String, today: CalendarDate?): String = WEEK_OF.replace(unreadOf(phrase, today), READ)

    fun weekOf(phrase: String, day: CalendarDate, today: CalendarDate?): ClosedRange<CalendarDate>? =
        weekAround(day).takeIf { WEEK_OF.containsMatchIn(unreadOf(phrase, today)) }

    private fun weekAround(day: CalendarDate): ClosedRange<CalendarDate> {
        val monday = day.plusDays(1L - day.dayOfWeek)
        return monday..monday.plusDays(WEEK - 1)
    }

    fun isCountedOn(phrase: String, today: CalendarDate?): Boolean = SPAN.containsMatchIn(countedIn(phrase, today))

    fun unreadOf(phrase: String, today: CalendarDate?): String {
        val said = TextFolder.fold(phrase)
        val counted = if (offset(said, today) == null) said else OFFSET.replaceFirst(said, "$READ ")

        val dated = listOf(dayMonth, MONTH_DAY).fold(ISO.replace(counted, READ)) { left, pattern ->
            pattern.replace(left) { if (monthsOf(it.value).isEmpty()) it.value else READ }
        }

        val spanned = PERIOD.replace(dated, READ_PERIOD)

        val named =
            (listOf(AHEAD, BACK, THIS_YEAR) + weekdays + FIXED.map { it.first }).fold(spanned) { left, pattern ->
                pattern.replace(left, READ)
            }

        return if (isEnd(said)) END_UNIT.replace(named, READ) else named
    }

    fun restOf(phrase: String, days: List<CalendarDate>, today: CalendarDate?): String =
        DAY_NUMBER.replace(unreadOf(phrase, today)) { said ->
            val (beside, ordinal) = said.destructured
            val number = beside.ifEmpty { ordinal }.toInt()
            if (days.any { it.day == number }) READ else said.value
        }

    fun spansOf(phrase: String, today: CalendarDate?): List<ClosedRange<CalendarDate>> {
        val day = of(phrase, today) ?: return emptyList()
        val said = TextFolder.fold(phrase)
        if (today == null || offset(said, today) != null || isoIn(said) != null) return listOf(day..day)

        val isWeekdayAlone = told(said, today) == null && !NEXT.containsMatchIn(said)
        val last = day.plusDays(-WEEK)
        return if (isWeekdayAlone) listOf(last..last, day..day) else listOf(periodOf(said, day, today) ?: day..day)
    }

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

    private fun weekdayIn(said: String): Int = weekdays.indexOfFirst { it.containsMatchIn(said) }

    private fun told(said: String, today: CalendarDate): CalendarDate? {
        val fixed = FIXED.firstOrNull { (words, _) -> words.containsMatchIn(said) }

        val weekday = weekdayIn(said)
        val day = named(said, today)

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

    // A month's name without its accent may be another word, unless a day is beside it: "marco" and "5 de marco".
    fun monthsOf(text: String): Set<Int> {
        val folded = TextFolder.words(text, withDigits = false).toSet()
        val written = LETTERS.findAll(text.composed().lowercase()).map { it.value }.toSet()
        val dated = datesIn(TextFolder.fold(text)).mapNotNull { (_, month) -> monthOf(month) }

        val named = months.indices.filter { index ->
            months[index].any { name -> name in if (TextFolder.fold(name) == name) folded else written }
        }

        return (named.map { it + 1 } + dated).toSet()
    }

    private fun monthOf(folded: String): Int? = months
        .indexOfFirst { names -> names.any { TextFolder.fold(it) == folded } }
        .takeIf { it >= 0 }
        ?.plus(1)

    private fun offset(said: String, today: CalendarDate?): CalendarDate? {
        val found = OFFSET.find(said) ?: return null
        val rest = said.substring(found.range.last + 1)
        val from = isoIn(rest) ?: isoIn(said) ?: today?.let { counted(rest, it) } ?: return null
        val span = found.groupValues
        val count = span[1].toLongOrNull() ?: COUNTS[span[1]] ?: 1L
        val isBefore = span[3].startsWith("before") || span[3].startsWith("antes")

        return shifted(
            from,
            if (isBefore) -count else count,
            span[2]
        )
    }

    private fun isoIn(said: String): CalendarDate? = ISO.find(said)?.let { match ->
        CalendarDate(
            year = match.groupValues[1].toInt(),
            month = match.groupValues[2].toInt(),
            day = match.groupValues[3].toInt()
        ).takeIf { it.isValid }
    }

    private fun datesIn(said: String): List<Triple<String, String, String>> {
        val dayFirst = dayMonth.findAll(input = said).map { it.groupValues }.map { Triple(it[1], it[2], it[3]) }
        val monthFirst = MONTH_DAY.findAll(input = said).map { it.groupValues }.map { Triple(it[2], it[1], it[3]) }
        return (dayFirst + monthFirst).toList()
    }

    private fun named(said: String, today: CalendarDate): CalendarDate? =
        datesIn(said).firstNotNullOfOrNull { (day, month, year) ->
            monthOf(month)
                ?.let { CalendarDate(year.toIntOrNull() ?: today.year, it, day.toInt()) }
                ?.takeIf { it.isValid }
        }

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
                base.copy(day = CalendarDate.lengthOfMonth(base.year, base.month))
            }

            else -> {
                null
            }
        }
    }

    private fun isEnd(said: String): Boolean =
        "end of" in said || "fin de" in said || "final de" in said

    private fun coming(weekday: Int, today: CalendarDate): CalendarDate {
        val ahead = (weekday - today.dayOfWeek).mod(CalendarDate.DAYS_IN_WEEK)
        val days = if (ahead == 0) WEEK else ahead.toLong()
        return today.plusDays(days)
    }

    companion object {
        private const val WEEK = 7L
        private val ISO = Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})")

        // At most five digits: anything further is no calendar day.
        private val AHEAD = Regex("\\b(?:in|en|dentro de) (\\d{1,5}) ([a-z]+)")
        private val BACK = Regex("\\b(\\d{1,5}) ([a-z]+) ago|hace (\\d{1,5}) ([a-z]+)")

        private val MONTH_DAY = Regex("\\b([a-z]+) (\\d{1,2})(?:st|nd|rd|th)?\\b(?:,? (\\d{4}))?")
        private val LETTER = Regex("\\p{L}")
        private val LETTERS = Regex("\\p{L}+")

        // "Mañana" after an article is the morning, not tomorrow: "hoy por la mañana" is today.
        private val FIXED = listOf(
            "day after tomorrow|pasado manana" to 2L,
            "day before yesterday|anteayer|antier|antes de ayer" to -2L,
            "tomorrow|(?<!\\b(?:la|una|media|esta|misma) )manana" to 1L,
            "yesterday|ayer" to -1L,
            "today|hoy|tonight|this (?:morning|afternoon|evening)|esta (?:misma )?(?:manana|tarde|noche)" to 0L,
            "next week|proxima semana|semana que viene" to WEEK
        ).map { (words, days) -> Regex("\\b(?:$words)\\b") to days }

        // The phrases that place a day are written here for each of these.
        private val PLACED = AppLanguage.TRANSLATED.map { it.id }
        private val BY_LANGUAGE = ReplyLanguage.entries.associateWith { lazy { DatePhrases(it.tag) } }

        /** Days are read in the languages of the app and in [language], the one of the turn. */
        fun spokenIn(language: String?): DatePhrases = BY_LANGUAGE.getValue(ReplyLanguage.named(language)).value

        private fun namesOf(tags: List<String>): List<CalendarNames> =
            tags.filter { it != ReplyLanguage.ENGLISH.tag }.flatMap { calendarNamesOf(it) }

        fun written(date: CalendarDate): String = "${date.iso} (${CalendarNames.ENGLISH.weekdays[date.dayOfWeek - 1]})"

        // Any ending is its own: "Fridays", "Montagabend".
        private fun weekdaysOf(names: List<CalendarNames>): List<Regex> = List(CalendarDate.DAYS_IN_WEEK) { index ->
            val written = names.map { TextFolder.fold(it.weekdays[index]) }.distinct().joinToString("|")
            Regex("${WholeWord.START}(?:$written)\\p{L}*")
        }

        private const val LAST_DAY_OF_YEAR = 31

        private val NEXT_WEEK = listOf("next week", "proxima semana", "semana que viene")
        private val NEXT_MONTH = listOf("next month", "proximo mes", "mes que viene")
        private val NEXT_YEAR = listOf("next year", "proximo ano", "ano que viene")

        private val LAST = Regex(
            "\\b(?:last|previous|anterior|pasado(?! manana)|past (?:${CalendarNames.ENGLISH.weekdays.joinToString(
                "|"
            ) { it.lowercase() }}))\\b"
        )

        private val NEXT = Regex("\\b(next|proximo|que viene)\\b")

        private const val UNIT = "days?|weeks?|months?|years?|dias?|semanas?|mes|meses|anos?"
        private const val BEFORE = "before"
        private const val AFTER = "after"
        private const val SIDE = "$BEFORE|$AFTER|from|antes|despues|desde"
        private val OFFSET = Regex("\\b(\\d{1,5}|an?|one|two|three|un|una|dos|tres)\\s+($UNIT)\\s+($SIDE)\\b")

        private val SIGNED = Regex("^\\s*(\\S.*?)\\s*([+-])\\s*(\\d{1,5}\\s+(?:$UNIT))\\s*$")

        private const val READ = "§"
        private const val READ_PERIOD = "¤"

        private val PERIOD = Regex("\\b(?:${(NEXT_MONTH + NEXT_YEAR).joinToString("|")})\\b")
        private val THIS_YEAR = Regex("\\b(?:this year|este ano)\\b")
        private val END_UNIT = Regex("\\b(?:month|year|mes|ano)\\b")

        private val DAY_NUMBER = Regex(
            "(?:(?:$READ,?|\\b(?:el|the|dia|day))\\s+(\\d{1,2})(?:st|nd|rd|th)?|\\b(\\d{1,2})(?:st|nd|rd|th))\\b" +
                "(?![:.]\\d|${TimeOfDay.HALF})"
        )

        private val SPAN = Regex("\\b(?:$UNIT)\\s+(?:$SIDE)\\s+(?:(?:de|del|el|la|the)\\s+)*$READ")

        private val WEEK_OF = Regex("\\b(?:week|semana)\\s+(?:of|de|del)\\s+(?:(?:the|el|la)\\s+)?$READ")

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
}
