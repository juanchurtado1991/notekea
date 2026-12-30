package app.notekea.core.domain.time

import app.notekea.core.domain.StringPatterns

class PossibleDays(pattern: String, languages: List<CalendarNames> = emptyList()) {
    private val english = MomentFormat()
    private val tokens = MomentFormat.tokensOf(pattern)
    private val fields = tokens.filterNot { it.isLiteral }.map { it.text }
    private val shape = Regex(shapeOf(tokens))

    private val known = fields.distinct().associateWith { field ->
        languages
            .flatMap { MomentFormat.namesOf(field, it).withIndex() }
            .groupBy({ MomentFormat.keyOf(it.value) }, { it.index })
    }

    fun of(name: String): List<CalendarDate> {
        val values = shape
            .matchEntire(MomentFormat.keyOf(name))
            ?.groupValues
            ?.drop(n = 1) ?: return emptyList()

        val written = fields.zip(values)

        return daysWith(written.toMap()).filter { day ->
            written.all { (field, text) -> isOf(day, field, text) }
        }
    }

    private fun daysWith(numbers: Map<String, String>): List<CalendarDate> {
        val year = numbers[MomentFormat.YEAR]?.toInt()
            ?: numbers[MomentFormat.SHORT_YEAR]?.let { MomentFormat.CENTURY_START + it.toInt() }
            ?: return emptyList()

        val month = (numbers[MomentFormat.MONTH_PADDED] ?: numbers[MomentFormat.MONTH])?.toInt()
        val dayOfYear = numbers[MomentFormat.DAY_OF_YEAR_PADDED] ?: numbers[MomentFormat.DAY_OF_YEAR]

        val day = (numbers[MomentFormat.DAY_PADDED] ?: numbers[MomentFormat.DAY])?.toInt()
            ?: numbers[MomentFormat.DAY_ORDINAL]?.let { numberOf(it) }

        return when {
            day != null -> {
                (month?.let { listOf(it) } ?: MONTHS)
                    .map { CalendarDate(year, it, day) }
                    .filter { it.isValid }
            }

            dayOfYear != null -> {
                listOf(CalendarDate(year = year, month = 1, day = 1).plusDays(dayOfYear.toLong() - 1))
            }

            else -> {
                emptyList()
            }
        }
    }

    private fun isOf(day: CalendarDate, field: String, text: String): Boolean = when (field) {
        MomentFormat.DAY_ORDINAL -> {
            numberOf(text) == day.day
        }

        MomentFormat.MONTH_NAME, MomentFormat.MONTH_SHORT_NAME -> {
            mayStandFor(day.month - 1, field, text)
        }

        in MomentFormat.NAMES -> {
            mayStandFor(day.dayOfWeek - 1, field, text)
        }

        in MomentFormat.WEEKS -> {
            true
        }

        else -> {
            val written = MomentFormat.keyOf(english.format(LocalMoment(day), field))
            written.trimStart(StringPatterns.ZERO_CHAR) == text.trimStart(StringPatterns.ZERO_CHAR)
        }
    }

    private fun mayStandFor(index: Int, field: String, text: String): Boolean =
        known.getValue(field)[text]?.contains(index) ?: true

    private fun numberOf(ordinal: String): Int = ordinal.takeWhile { it.isDigit() }.toInt()

    private companion object {
        const val ANY_NAME = "([^/]+?)"
        const val MARKS = "[^\\p{L}\\p{M}\\p{N}/]+"
        val MARK = Regex(MARKS)
        val MONTHS = (1..12).toList()

        fun shapeOf(tokens: List<MomentFormat.Token>): String {
            val pieces = tokens.flatMap { token ->
                if (token.isLiteral) literalPiecesOf(token.text) else listOf(fieldPieceOf(token.text))
            }

            return pieces
                .filterIndexed { index, piece -> piece != MARKS || pieces.getOrNull(index - 1) != MARKS }
                .joinToString("")
        }

        fun literalPiecesOf(text: String): List<String> = MomentFormat
            .keyOf(text)
            .map { it.toString() }
            .map { if (MARK.matches(it)) MARKS else Regex.escape(it) }

        fun fieldPieceOf(field: String): String = when (field) {
            MomentFormat.DAY_ORDINAL -> MomentFormat.ANY_ORDINAL
            MomentFormat.MONTH_PADDED, MomentFormat.DAY_PADDED -> MomentFormat.numberPatternOf(MomentFormat.DAY)
            else -> MomentFormat.numberPatternOf(field).takeUnless { it == MomentFormat.ANY_TEXT } ?: ANY_NAME
        }
    }
}
