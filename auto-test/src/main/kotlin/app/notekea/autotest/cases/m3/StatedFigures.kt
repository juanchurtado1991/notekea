package app.notekea.autotest.cases.m3

import java.text.Normalizer

/**
 * The figures a text states, by their value: "2 1/2", "2½", "2.5" and "2,5" are one, whatever language is around them.
 * A list's numbers and a citation's ("[1]") state nothing.
 */
internal object StatedFigures {
    private val NOT_STATED = Regex("""^\s*\d+[.)]\s|\[\d+]""", RegexOption.MULTILINE)
    private val FRACTION_SIGN = Regex("""[¼-¾⅐-⅞]""")
    private val FIGURE = Regex("""(?:(\d+)[\s\u00A0\u202F]+)?(\d+)/(\d+)|\d+(?:[.,]\d+)?""")
    private const val FRACTION_SLASH = '\u2044'

    fun of(text: String): Set<Double> {
        val written = FRACTION_SIGN.replace(NOT_STATED.replace(text, " ")) { sign ->
            " " + Normalizer.normalize(sign.value, Normalizer.Form.NFKC).replace(FRACTION_SLASH, '/')
        }

        return FIGURE.findAll(written).mapTo(mutableSetOf()) { valueOf(it) }
    }

    private fun valueOf(figure: MatchResult): Double {
        val (whole, part, parts) = figure.destructured
        if (parts.isEmpty()) return figure.value.replace(',', '.').toDouble()
        return (whole.toDoubleOrNull() ?: 0.0) + part.toDouble() / parts.toDouble()
    }
}
