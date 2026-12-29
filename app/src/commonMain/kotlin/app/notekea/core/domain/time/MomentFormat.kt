package app.notekea.core.domain.time

import app.notekea.core.platform.composed

/**
 * Dates written and read with Moment.js format strings, as Obsidian names daily notes and fills templates, with the
 * names and the digits of [names]: English unless told otherwise. Bracketed text and non-token characters are written
 * as they are, but for their digits, as Moment.js does.
 */
class MomentFormat(private val names: CalendarNames = CalendarNames.ENGLISH) {
    // Moment.js counts the weeks of English in its own way, those of most other languages as ISO does.
    private val weeks = if (names.months == CalendarNames.ENGLISH.months) WeekCount.ENGLISH else WeekCount.ISO

    // Daily notes read every note name with the same pattern: its tokens and regular expression are built once.
    private val readers = mutableMapOf<String, Reader>()

    fun format(moment: LocalMoment, pattern: String): String =
        ScriptDigits.toScriptOf(names.zero, written(tokensOf(pattern), moment, null))

    /**
     * The date [text] names in [pattern], or null: only a real day whose name, written again with [pattern], is
     * [text], whatever their case, their digits, their punctuation and however their accents are written.
     */
    fun parseDate(text: String, pattern: String): CalendarDate? = read(text, pattern)?.first

    /** The number of the day as [text], a date in [pattern], writes it (`3rd`, `1er`), in `0` to `9`; null for none. */
    fun ordinalIn(text: String, pattern: String): String? = read(text, pattern)?.second

    // The date with its ordinal as written: a language whose ordinals are not known takes any.
    private fun read(text: String, pattern: String): Pair<CalendarDate, String?>? {
        val reader = readers.getOrPut(pattern) { readerOf(pattern) }
        val key = keyOf(text)

        val values = reader.regex
            .matchEntire(key)
            ?.groupValues
            ?.drop(n = 1) ?: return null

        val fields = reader.captured.zip(values).toMap()

        val date = dateOf(fields)?.takeIf { it.isValid } ?: return null
        val ordinal = fields[DAY_ORDINAL]
        val again = written(reader.tokens, LocalMoment(date), ordinal.takeIf { names.ordinals == null })

        return (date to ordinal).takeIf { withMarksAlike(keyOf(again)) == withMarksAlike(key) }
    }

    /** [ordinal] in place of the day's own, when it is given. */
    private fun written(tokens: List<Token>, moment: LocalMoment, ordinal: String?): String = tokens
        .joinToString("") { token ->
            when {
                token.isLiteral -> token.text
                token.text == DAY_ORDINAL && ordinal != null -> ordinal
                else -> write(token.text, moment)
            }
        }

    private fun readerOf(pattern: String): Reader {
        val tokens = tokensOf(pattern)

        val regex = Regex(
            tokens.joinToString("", "^", "$") { token ->
                if (token.isLiteral) literalPatternOf(token.text) else readPatternOf(token.text)
            }
        )

        val captured = tokens
            .filterNot { it.isLiteral || readPatternOf(it.text).startsWith(NON_CAPTURING) }
            .map { it.text }

        return Reader(tokens, regex, captured)
    }

    private fun dateOf(fields: Map<String, String>): CalendarDate? {
        val year = fields[YEAR]?.toIntOrNull()
            ?: fields[SHORT_YEAR]?.toIntOrNull()?.let {
                CENTURY_START + it
            }
            ?: return null

        val dayOfYear = (fields[DAY_OF_YEAR_PADDED] ?: fields[DAY_OF_YEAR])?.toIntOrNull()

        val month = (fields[MONTH_PADDED] ?: fields[MONTH])?.toIntOrNull()
            ?: fields[MONTH_NAME]?.let { numberOf(it, names.months) }
            ?: fields[MONTH_SHORT_NAME]?.let { numberOf(it, names.shortMonths) }

        val day = (fields[DAY_PADDED] ?: fields[DAY])?.toIntOrNull()
            ?: fields[DAY_ORDINAL]?.takeWhile { it.isDigit() }?.toIntOrNull()

        return when {
            month != null && day != null -> {
                CalendarDate(year, month, day)
            }

            dayOfYear != null -> {
                CalendarDate(year = year, month = 1, day = 1).plusDays(dayOfYear - 1L)
            }

            else -> {
                null
            }
        }
    }

    private fun write(token: String, moment: LocalMoment): String {
        val date = moment.date

        return when (token) {
            YEAR -> {
                date.year.toString().padStart(YEAR_DIGITS, ZERO)
            }

            SHORT_YEAR -> {
                date.year.mod(CENTURY).twoDigits()
            }

            QUARTER -> {
                ((date.month - 1) / MONTHS_IN_QUARTER + 1).toString()
            }

            MONTH_NAME -> {
                names.months[date.month - 1]
            }

            MONTH_SHORT_NAME -> {
                names.shortMonths[date.month - 1]
            }

            MONTH_PADDED -> {
                date.month.twoDigits()
            }

            MONTH -> {
                date.month.toString()
            }

            DAY_OF_YEAR_PADDED -> {
                date.dayOfYear.toString().padStart(DAY_OF_YEAR_DIGITS, ZERO)
            }

            DAY_OF_YEAR -> {
                date.dayOfYear.toString()
            }

            DAY_ORDINAL -> {
                names.ordinals?.get(date.day - 1) ?: date.day.toString()
            }

            DAY_PADDED -> {
                date.day.twoDigits()
            }

            DAY -> {
                date.day.toString()
            }

            else -> {
                writeWeekOrTime(token, moment)
            }
        }
    }

    private fun writeWeekOrTime(token: String, moment: LocalMoment): String {
        val (isoYear, isoWeek) = moment.date.weekIn(WeekCount.ISO)
        val (weekYear, week) = moment.date.weekIn(weeks)
        val weekday = names.weekdays[moment.date.dayOfWeek - 1]
        val hourFromOne = (moment.hour + HOURS_IN_DAY - 1) % HOURS_IN_DAY + 1
        val twelveHour = (moment.hour + HOURS_IN_HALF_DAY - 1) % HOURS_IN_HALF_DAY + 1

        return when (token) {
            WEEKDAY_NAME -> weekday
            WEEKDAY_SHORT_NAME -> names.shortWeekdays[moment.date.dayOfWeek - 1]
            WEEKDAY_MIN_NAME -> weekday.take(MIN_NAME_LENGTH)
            WEEKDAY_NUMBER -> (moment.date.dayOfWeek % CalendarDate.DAYS_IN_WEEK).toString()
            WEEKDAY_OF_WEEK -> weeks.dayIndexOf(moment.date).toString()
            ISO_WEEKDAY -> moment.date.dayOfWeek.toString()
            WEEK_YEAR -> weekYear.toString()
            SHORT_WEEK_YEAR -> weekYear.mod(CENTURY).twoDigits()
            WEEK_PADDED -> week.twoDigits()
            WEEK -> week.toString()
            ISO_WEEK_YEAR -> isoYear.toString()
            SHORT_ISO_WEEK_YEAR -> isoYear.mod(CENTURY).twoDigits()
            ISO_WEEK_PADDED -> isoWeek.twoDigits()
            ISO_WEEK -> isoWeek.toString()
            HOUR_FROM_ONE_PADDED -> hourFromOne.twoDigits()
            HOUR_FROM_ONE -> hourFromOne.toString()
            HOUR_PADDED -> moment.hour.twoDigits()
            HOUR -> moment.hour.toString()
            TWELVE_HOUR_PADDED -> twelveHour.twoDigits()
            TWELVE_HOUR -> twelveHour.toString()
            MINUTE_PADDED -> moment.minute.twoDigits()
            MINUTE -> moment.minute.toString()
            SECOND_PADDED -> moment.second.twoDigits()
            SECOND -> moment.second.toString()
            MERIDIEM_UPPER -> if (moment.hour < HOURS_IN_HALF_DAY) AM else PM
            else -> (if (moment.hour < HOURS_IN_HALF_DAY) AM else PM).lowercase()
        }
    }

    /** A captured group for the fields that name the date, a non-capturing one for the rest. */
    private fun readPatternOf(token: String): String = when (token) {
        MONTH_NAME -> anyOf(names.months)
        MONTH_SHORT_NAME -> anyOf(names.shortMonths)
        DAY_ORDINAL -> names.ordinals?.let { anyOf(it) } ?: ANY_ORDINAL
        else -> numberPatternOf(token)
    }

    /** From 1, as months are counted. */
    private fun numberOf(name: String, written: List<String>): Int = written.indexOfFirst { keyOf(it) == name } + 1

    /** [captured] are the tokens whose text the groups of [regex] hold, in their order. */
    private class Reader(
        val tokens: List<Token>,
        val regex: Regex,
        val captured: List<String>
    )

    /** [isUnwritten]: Moment.js writes something for it, and Notekea its own text. */
    internal data class Token(
        val text: String,
        val isLiteral: Boolean,
        val isUnwritten: Boolean = false
    )

    companion object {
        /** Obsidian's default daily note format. */
        const val ISO_DATE = "YYYY-MM-DD"

        /** The format of `{{time}}` in Obsidian's templates. */
        const val SHORT_TIME = "HH:mm"
        private const val AM = "AM"
        internal const val ANY_ORDINAL = "(\\d{1,2}[^\\d\\s]*)"
        private const val ANY_PUNCTUATION = "(?!/)\\p{P}"
        internal const val ANY_TEXT = "(?:.+?)"
        private const val CENTURY = 100
        internal const val CENTURY_START = 2000
        internal const val DAY = "D"
        internal const val DAY_OF_YEAR = "DDD"
        private const val DAY_OF_YEAR_DIGITS = 3
        internal const val DAY_OF_YEAR_PADDED = "DDDD"
        internal const val DAY_ORDINAL = "Do"
        internal const val DAY_PADDED = "DD"
        private const val ESCAPE_CLOSE = ']'
        private const val ESCAPE_OPEN = '['
        private const val HOUR = "H"
        private const val HOUR_PADDED = "HH"
        private const val HOUR_FROM_ONE = "k"
        private const val HOUR_FROM_ONE_PADDED = "kk"
        private const val HOURS_IN_DAY = 24
        private const val HOURS_IN_HALF_DAY = 12
        private const val ISO_WEEK = "W"
        private const val ISO_WEEK_PADDED = "WW"
        private const val ISO_WEEK_YEAR = "GGGG"
        private const val ISO_WEEKDAY = "E"
        private const val MERIDIEM_LOWER = "a"
        private const val MERIDIEM_UPPER = "A"
        private const val MIN_NAME_LENGTH = 2
        private const val MINUTE = "m"
        private const val MINUTE_PADDED = "mm"
        internal const val MONTH = "M"
        internal const val MONTH_NAME = "MMMM"
        internal const val MONTH_PADDED = "MM"
        internal const val MONTH_SHORT_NAME = "MMM"
        private const val MONTHS_IN_QUARTER = 3
        private const val NON_CAPTURING = "(?:"
        private const val PM = "PM"
        private const val PUNCTUATION = "-"
        private const val QUARTER = "Q"
        private const val SECOND = "s"
        private const val SECOND_PADDED = "ss"
        private const val SHORT_ISO_WEEK_YEAR = "GG"
        private const val SHORT_WEEK_YEAR = "gg"
        internal const val SHORT_YEAR = "YY"
        private const val TWELVE_HOUR = "h"
        private const val TWELVE_HOUR_PADDED = "hh"
        private const val WEEK = "w"
        private const val WEEK_PADDED = "ww"
        private const val WEEK_YEAR = "gggg"
        private const val WEEKDAY_MIN_NAME = "dd"
        private const val WEEKDAY_NAME = "dddd"
        private const val WEEKDAY_NUMBER = "d"
        private const val WEEKDAY_OF_WEEK = "e"
        private const val WEEKDAY_SHORT_NAME = "ddd"
        internal const val YEAR = "YYYY"
        private const val YEAR_DIGITS = 4
        private const val ZERO = '0'
        private val TOKENS = listOf(
            YEAR,
            SHORT_YEAR,
            QUARTER,
            MONTH_NAME,
            MONTH_SHORT_NAME,
            MONTH_PADDED,
            MONTH,
            DAY_OF_YEAR_PADDED,
            DAY_OF_YEAR,
            DAY_ORDINAL,
            DAY_PADDED,
            DAY,
            WEEKDAY_NAME,
            WEEKDAY_SHORT_NAME,
            WEEKDAY_MIN_NAME,
            WEEKDAY_NUMBER,
            WEEKDAY_OF_WEEK,
            ISO_WEEKDAY,
            WEEK_YEAR,
            SHORT_WEEK_YEAR,
            WEEK_PADDED,
            WEEK,
            ISO_WEEK_YEAR,
            SHORT_ISO_WEEK_YEAR,
            ISO_WEEK_PADDED,
            ISO_WEEK,
            HOUR_FROM_ONE_PADDED,
            HOUR_FROM_ONE,
            HOUR_PADDED,
            HOUR,
            TWELVE_HOUR_PADDED,
            TWELVE_HOUR,
            MINUTE_PADDED,
            MINUTE,
            SECOND_PADDED,
            SECOND,
            MERIDIEM_UPPER,
            MERIDIEM_LOWER
        )

        // Moment.js's other tokens: ordinals but the day's, whole dates (`LL`), zones, eras and fractions of a second.
        private val UNWRITTEN =
            Regex("[MQwW]o|DDDo|do|Y{5,6}|yo|y{1,4}|g{5}|G{5}|N{1,5}|S{1,9}|[xX]|z{1,2}|Z{1,2}|LTS?|L{1,4}|l{1,4}")
        private val SHORT_NAMES = setOf(MONTH_SHORT_NAME, WEEKDAY_SHORT_NAME)
        private val PUNCTUATION_MARK = Regex(ANY_PUNCTUATION)
        internal val NAMES = SHORT_NAMES + setOf(MONTH_NAME, WEEKDAY_NAME, WEEKDAY_MIN_NAME, DAY_ORDINAL)

        /** What a language counts in its own way. */
        internal val WEEKS =
            setOf(WEEK_YEAR, SHORT_WEEK_YEAR, WEEK_PADDED, WEEK, WEEKDAY_OF_WEEK)

        /** Whether every token of [pattern] is one Notekea knows how to write. */
        fun canWrite(pattern: String): Boolean = tokensOf(pattern).none { it.isUnwritten }

        /** Whether [pattern] writes something that changes with the language. */
        fun isOfLanguage(pattern: String): Boolean =
            tokensOf(pattern).any { !it.isLiteral && (it.text in NAMES || it.text in WEEKS) }

        /** Whether [pattern] writes a month or a weekday shortened, which one language does in several ways. */
        fun hasShortNames(pattern: String): Boolean = tokensOf(pattern).any { !it.isLiteral && it.text in SHORT_NAMES }

        /**
         * What a date in [pattern] looks like: its numbers and its literal text in place, with any text for the names
         * of its month and weekday, or one of those of [languages] when they are given.
         */
        fun shapeOf(pattern: String, languages: List<CalendarNames> = emptyList()): DateShape {
            val shape = tokensOf(pattern).joinToString("", "^", "$") {
                if (it.isLiteral) literalPatternOf(it.text) else shapeOf(it, languages)
            }

            return DateShape(Regex(shape))
        }

        private fun shapeOf(token: Token, languages: List<CalendarNames>): String {
            if (token.text == DAY_ORDINAL) return ANY_ORDINAL
            val names = languages.flatMap { namesOf(token.text, it) }
            return if (names.isEmpty()) numberPatternOf(token.text) else anyOf(names)
        }

        internal fun namesOf(token: String, language: CalendarNames): List<String> = when (token) {
            MONTH_NAME -> language.months
            MONTH_SHORT_NAME -> language.shortMonths
            WEEKDAY_NAME -> language.weekdays
            WEEKDAY_SHORT_NAME -> language.shortWeekdays
            WEEKDAY_MIN_NAME -> language.weekdays.map { it.take(MIN_NAME_LENGTH) }
            else -> emptyList()
        }

        internal fun numberPatternOf(token: String): String = when (token) {
            YEAR -> "(\\d{4})"
            SHORT_YEAR, MONTH_PADDED, DAY_PADDED -> "(\\d{2})"
            MONTH, DAY -> "(\\d{1,2})"
            DAY_OF_YEAR_PADDED -> "(\\d{3})"
            DAY_OF_YEAR -> "(\\d{1,3})"
            else -> ANY_TEXT
        }

        private fun anyOf(written: List<String>): String = written
            .map { keyOf(it) }
            .distinct()
            .joinToString("|", "(", ")") { Regex.escape(it) }

        // As the disk is asked for a name: "Décembre", its accent joined or apart, is "décembre". A number is one in
        // the digits of any script.
        internal fun keyOf(text: String): String = ScriptDigits.toWestern(text.composed().lowercase())

        /** [text] with every mark of punctuation as one, but for the `/` between folders. */
        internal fun withMarksAlike(text: String): String = text.replace(PUNCTUATION_MARK, PUNCTUATION)

        // A mark of the format stands for any: Obsidian in Arabic, Persian or Kurdish writes its "," as "،".
        private fun literalPatternOf(text: String): String = keyOf(text)
            .map { it.toString() }
            .joinToString("") { if (PUNCTUATION_MARK.matches(it)) ANY_PUNCTUATION else Regex.escape(it) }

        /** [pattern] cut into tokens and literal text, the longest token first where several start alike. */
        internal fun tokensOf(pattern: String): List<Token> {
            val tokens = mutableListOf<Token>()
            var index = 0

            while (index < pattern.length) {
                if (pattern[index] == ESCAPE_OPEN) {
                    val end = pattern
                        .indexOf(
                            char = ESCAPE_CLOSE,
                            startIndex = index
                        ).takeIf { it > 0 } ?: pattern.length

                    tokens += Token(
                        pattern.substring(
                            index + 1,
                            end
                        ),
                        true
                    )

                    index = end + 1
                    continue
                }

                val unwritten = UNWRITTEN.matchAt(pattern, index)?.value
                val token = TOKENS.firstOrNull { unwritten == null && pattern.startsWith(it, index) }
                val text = unwritten ?: token ?: pattern[index].toString()
                tokens += Token(text, token == null, unwritten != null)
                index += text.length
            }

            return tokens
        }
    }
}
