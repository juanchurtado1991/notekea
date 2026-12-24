package app.notekea.core.domain.time

import app.notekea.core.platform.composed

/**
 * Dates written and read with Moment.js format strings, as Obsidian names daily notes and fills templates, with the
 * names of [names]: English unless told otherwise. Bracketed text and non-token characters are written as they are.
 */
class MomentFormat(private val names: CalendarNames = CalendarNames.ENGLISH) {
    // Daily notes read every note name with the same pattern: its tokens and regular expression are built once.
    private val readers = mutableMapOf<String, Reader>()
    private val shapes = mutableMapOf<String, Regex>()

    fun format(moment: LocalMoment, pattern: String): String = written(tokensOf(pattern), moment, null)

    /**
     * The date [text] names in [pattern], or null: only a real day whose name, written again with [pattern], is
     * [text], whatever their case and however their accents are written.
     */
    fun parseDate(text: String, pattern: String): CalendarDate? = read(text, pattern)?.first

    /** How [text], a date in [pattern], writes the number of its day (`3rd`, `1er`); null when it does not. */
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

        return (date to ordinal).takeIf { keyOf(again) == key }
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
                if (token.isLiteral) {
                    Regex.escape(
                        keyOf(token.text)
                    )
                } else {
                    readPatternOf(token.text)
                }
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
        val (weekYear, week) = moment.date.isoWeek
        val weekday = CalendarNames.ENGLISH.weekdays[moment.date.dayOfWeek - 1]
        val twelveHour = (moment.hour + HOURS_IN_HALF_DAY - 1) % HOURS_IN_HALF_DAY + 1

        return when (token) {
            WEEKDAY_NAME -> weekday
            WEEKDAY_SHORT_NAME -> names.shortWeekdays[moment.date.dayOfWeek - 1]
            WEEKDAY_MIN_NAME -> weekday.take(MIN_NAME_LENGTH)
            WEEKDAY_NUMBER -> (moment.date.dayOfWeek % CalendarDate.DAYS_IN_WEEK).toString()
            ISO_WEEK_YEAR -> weekYear.toString()
            ISO_WEEK_PADDED -> week.twoDigits()
            ISO_WEEK -> week.toString()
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

    /** Whether [text] may be a date in [pattern] in some language: its numbers and its literal text are in place. */
    fun mayBeDate(text: String, pattern: String): Boolean = shapes
        .getOrPut(pattern) {
            val shape = tokensOf(pattern).joinToString("", "^", "$") {
                if (it.isLiteral) Regex.escape(keyOf(it.text)) else shapeOf(it.text)
            }

            Regex(shape)
        }.matches(keyOf(text))

    private fun shapeOf(token: String): String = when (token) {
        DAY_ORDINAL -> ANY_ORDINAL
        MONTH_NAME, MONTH_SHORT_NAME -> ANY_TEXT
        else -> readPatternOf(token)
    }

    /** A captured group for the fields that name the date, a non-capturing one for the rest. */
    private fun readPatternOf(token: String): String = when (token) {
        YEAR -> {
            "(\\d{4})"
        }

        SHORT_YEAR, MONTH_PADDED, DAY_PADDED -> {
            "(\\d{2})"
        }

        MONTH, DAY -> {
            "(\\d{1,2})"
        }

        MONTH_NAME -> {
            anyOf(names.months)
        }

        MONTH_SHORT_NAME -> {
            anyOf(names.shortMonths)
        }

        DAY_ORDINAL -> {
            names.ordinals?.let { anyOf(it) } ?: ANY_ORDINAL
        }

        DAY_OF_YEAR_PADDED -> {
            "(\\d{3})"
        }

        DAY_OF_YEAR -> {
            "(\\d{1,3})"
        }

        else -> {
            ANY_TEXT
        }
    }

    private fun anyOf(written: List<String>): String = written.joinToString("|", "(", ")") { Regex.escape(keyOf(it)) }

    /** From 1, as months are counted. */
    private fun numberOf(name: String, written: List<String>): Int = written.indexOfFirst { keyOf(it) == name } + 1

    // As the disk is asked for a name: "Décembre", its accent joined or apart, is "décembre".
    private fun keyOf(text: String): String = text.composed().lowercase()

    /** [captured] are the tokens whose text the groups of [regex] hold, in their order. */
    private class Reader(
        val tokens: List<Token>,
        val regex: Regex,
        val captured: List<String>
    )

    private data class Token(
        val text: String,
        val isLiteral: Boolean
    )

    companion object {
        /** Obsidian's default daily note format. */
        const val ISO_DATE = "YYYY-MM-DD"

        /** The format of `{{time}}` in Obsidian's templates. */
        const val SHORT_TIME = "HH:mm"
        private const val AM = "AM"
        private const val ANY_ORDINAL = "(\\d{1,2}[^\\d\\s]*)"
        private const val ANY_TEXT = "(?:.+?)"
        private const val CENTURY = 100
        private const val CENTURY_START = 2000
        private const val DAY = "D"
        private const val DAY_OF_YEAR = "DDD"
        private const val DAY_OF_YEAR_DIGITS = 3
        private const val DAY_OF_YEAR_PADDED = "DDDD"
        private const val DAY_ORDINAL = "Do"
        private const val DAY_PADDED = "DD"
        private const val ESCAPE_CLOSE = ']'
        private const val ESCAPE_OPEN = '['
        private const val HOUR = "H"
        private const val HOUR_PADDED = "HH"
        private const val HOURS_IN_HALF_DAY = 12
        private const val ISO_WEEK = "W"
        private const val ISO_WEEK_PADDED = "WW"
        private const val ISO_WEEK_YEAR = "GGGG"
        private const val MERIDIEM_LOWER = "a"
        private const val MERIDIEM_UPPER = "A"
        private const val MIN_NAME_LENGTH = 2
        private const val MINUTE = "m"
        private const val MINUTE_PADDED = "mm"
        private const val MONTH = "M"
        private const val MONTH_NAME = "MMMM"
        private const val MONTH_PADDED = "MM"
        private const val MONTH_SHORT_NAME = "MMM"
        private const val MONTHS_IN_QUARTER = 3
        private const val NON_CAPTURING = "(?:"
        private const val PM = "PM"
        private const val QUARTER = "Q"
        private const val SECOND = "s"
        private const val SECOND_PADDED = "ss"
        private const val SHORT_YEAR = "YY"
        private const val TWELVE_HOUR = "h"
        private const val TWELVE_HOUR_PADDED = "hh"
        private const val WEEKDAY_MIN_NAME = "dd"
        private const val WEEKDAY_NAME = "dddd"
        private const val WEEKDAY_NUMBER = "d"
        private const val WEEKDAY_SHORT_NAME = "ddd"
        private const val YEAR = "YYYY"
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
            ISO_WEEK_YEAR,
            ISO_WEEK_PADDED,
            ISO_WEEK,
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
        private val SHORT_NAMES = setOf(MONTH_SHORT_NAME, WEEKDAY_SHORT_NAME)
        private val NAMES = SHORT_NAMES + setOf(MONTH_NAME, WEEKDAY_NAME, WEEKDAY_MIN_NAME, DAY_ORDINAL)

        /** Whether [pattern] writes something that changes with the language. */
        fun hasNames(pattern: String): Boolean = tokensOf(pattern).any { !it.isLiteral && it.text in NAMES }

        /** Whether [pattern] writes a month or a weekday shortened, which one language does in several ways. */
        fun hasShortNames(pattern: String): Boolean = tokensOf(pattern).any { !it.isLiteral && it.text in SHORT_NAMES }

        /** [pattern] cut into tokens and literal text, the longest token first where several start alike. */
        private fun tokensOf(pattern: String): List<Token> {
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

                val token = TOKENS.firstOrNull { pattern.startsWith(it, index) }

                tokens += Token(
                    token ?: pattern[index].toString(),
                    token == null
                )

                index += token?.length ?: 1
            }

            return tokens
        }
    }
}
