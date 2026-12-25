package app.notekea.autotest.cases.m3

import java.text.Normalizer

/**
 * The figures a text states, by their value: "2 1/2", "2½", "2.5" and "2,5" are one, whatever language is around them.
 * A list's numbers and a citation's ("[1]") state nothing.
 */
internal object StatedFigures {
    private val NOT_STATED = Regex("""^\s*\d+[.)]\s|\[\d+]""", RegexOption.MULTILINE)
    private val FRACTION_SIGN = Regex("""[¼-¾⅐-⅞]""")
    private const val FIGURE = """(?:(?:(\d+)[\s\u00A0\u202F]+)?(\d+)/(\d+)|\d+(?:[.,]\d+)?)"""

    // Up to the unit there is no other figure, nor the end of the sentence.
    private const val UNTIL_UNIT = """(?=[^\d.\n]*?\b"""
    private const val FRACTION_SLASH = '\u2044'

    fun of(text: String): Set<Double> = valuesOf(Regex(FIGURE), text)

    /** The ones that count [unit] ("cup"): "5 hours" is no figure of minutes. */
    fun of(text: String, unit: String): Set<Double> =
        valuesOf(Regex("$FIGURE$UNTIL_UNIT${Regex.escape(unit)})", RegexOption.IGNORE_CASE), text)

    private fun valuesOf(figure: Regex, text: String): Set<Double> {
        val written = FRACTION_SIGN.replace(NOT_STATED.replace(text, " ")) { sign ->
            " " + Normalizer.normalize(sign.value, Normalizer.Form.NFKC).replace(FRACTION_SLASH, '/')
        }

        return figure.findAll(written).mapTo(mutableSetOf()) { valueOf(it) }
    }

    private fun valueOf(figure: MatchResult): Double {
        val (whole, part, parts) = figure.destructured
        if (parts.isEmpty()) return figure.value.replace(',', '.').toDouble()
        return (whole.toDoubleOrNull() ?: 0.0) + part.toDouble() / parts.toDouble()
    }
}
