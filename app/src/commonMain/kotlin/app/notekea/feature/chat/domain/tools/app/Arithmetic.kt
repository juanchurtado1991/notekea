package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.figures.Figure
import app.notekea.core.common.figures.FigureValues
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

/** A figure like "1.234", ambiguous between English and Spanish style, is read as English. */
internal object Arithmetic {
    private val PERCENT_OF = Regex("(\\d+(?:\\.\\d+)?)%\\s*of\\s*")
    private val PERCENT = Regex("(\\d+(?:\\.\\d+)?)%")
    private val FIGURE = Regex("${FigureValues.MIXED}|\\d+(?:[.,]\\d+)*")
    private val TIMES = Regex("(?<=[\\d)])\\s*[x×·]\\s*(?=[\\d(])")
    private val TOKEN = Regex("\\d+(?:\\.\\d+)?|[-+*/^()]")
    private const val NEGATE = "~"
    private const val DECIMALS = 10_000L
    private const val DECIMAL_PLACES = 4
    private const val DECIMAL_MARK = '.'
    private const val THOUSAND = 1_000
    private const val WHOLE_LIMIT = 1e15

    // A minus before a number binds less than a power: -2^2 is -(2^2).
    private val PRECEDENCE = mapOf("+" to 1, "-" to 1, "*" to 2, "/" to 2, NEGATE to 3, "^" to 4)
    private val RIGHT = setOf("^", NEGATE)

    fun valueOf(expression: String, known: List<Figure> = emptyList()): Double? {
        val written = expression
            .lowercase()
            .replace(FIGURE) { plainOf(it.value, known) }
            .replace(regex = PERCENT_OF, replacement = "($1/100)*")
            .replace(regex = PERCENT, replacement = "($1/100)")
            .replace(regex = TIMES, replacement = "*")
            .replace(oldValue = "÷", newValue = "/")
            .filterNot { it.isWhitespace() }

        val tokens = TOKEN
            .findAll(input = written)
            .map { it.value }
            .toList()

        val isAllRead = written.isNotEmpty() && tokens.sumOf { it.length } == written.length
        if (!isAllRead) return null

        return evaluated(postfixOf(tokens) ?: return null)?.takeIf {
            it.isFinite()
        }
    }

    private fun plainOf(figure: String, known: List<Figure>): String = known
        .firstOrNull { it.written == figure }
        ?.let { written(abs(it.value)) }
        ?: FigureValues.plainOf(figure, DECIMAL_MARK)

    fun assumedIn(figures: List<Figure>): List<String> =
        figures.filter { it.isUnclear }.map { "${it.written} = ${written(it.value)}" }.distinct()

    /** Three decimals that could read as thousands get a fourth: 1.234 is written 1.2340. */
    fun written(value: Double): String {
        if (abs(value) >= WHOLE_LIMIT) return value.toString()

        val scaled = round(abs(value) * DECIMALS).toLong()
        val whole = scaled / DECIMALS

        val decimals = (scaled % DECIMALS)
            .toString()
            .padStart(length = DECIMAL_PLACES, padChar = '0')
            .trimEnd('0')

        val isTwoWay = decimals.length == DECIMAL_PLACES - 1 && whole in 1 until THOUSAND
        val shown = if (isTwoWay) "${decimals}0" else decimals

        val sign = if (value < 0 && scaled > 0) "-" else ""

        return if (shown.isEmpty()) "$sign$whole" else "$sign$whole.$shown"
    }

    private fun postfixOf(tokens: List<String>): List<String>? {
        val output = mutableListOf<String>()
        val waiting = ArrayDeque<String>()
        var previous: String? = null

        tokens.forEach { token ->
            val isUnaryMinus = token == "-" && (
                previous == null ||
                    previous in PRECEDENCE ||
                    previous == "("
            )

            val operator = if (isUnaryMinus) NEGATE else token

            when {
                operator.first().isDigit() -> {
                    output += operator
                }

                operator == "(" -> {
                    waiting.addLast(operator)
                }

                operator == ")" -> {
                    while (waiting.lastOrNull() in PRECEDENCE) output += waiting.removeLast()
                    waiting.removeLastOrNull() ?: return null
                }

                operator == NEGATE -> {
                    waiting.addLast(operator)
                }

                else -> {
                    while (bindsBefore(operator, waiting.lastOrNull())) {
                        output += waiting.removeLast()
                    }

                    waiting.addLast(operator)
                }
            }

            previous = operator
        }

        if ("(" in waiting) return null

        return output + waiting.reversed()
    }

    private fun bindsBefore(operator: String, waiting: String?): Boolean {
        val held = PRECEDENCE[waiting] ?: return false
        val coming = PRECEDENCE.getValue(operator)
        return held > coming || (held == coming && operator !in RIGHT)
    }

    private fun evaluated(postfix: List<String>): Double? {
        val values = ArrayDeque<Double>()

        postfix.forEach { token ->
            val number = token.toDoubleOrNull()

            when {
                number != null -> {
                    values.addLast(number)
                }

                token == NEGATE -> {
                    val value = values.removeLastOrNull() ?: return null
                    values.addLast(-value)
                }

                else -> {
                    val right = values.removeLastOrNull() ?: return null
                    val left = values.removeLastOrNull() ?: return null

                    val result = when (token) {
                        "+" -> left + right
                        "-" -> left - right
                        "*" -> left * right
                        "/" -> left / right
                        else -> left.pow(right)
                    }

                    values.addLast(result)
                }
            }
        }

        return values.singleOrNull()
    }
}
