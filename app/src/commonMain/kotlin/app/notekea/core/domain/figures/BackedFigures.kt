package app.notekea.core.domain.figures

/**
 * Figures of a text written from notes that the notes do not hold. One-digit numbers and sums of copied figures
 * ([WorkedFigures]) are left out, so a right total is not taken for a made-up one.
 */
internal object BackedFigures {
    private val FIGURE = Regex("\\d[\\d.,]*")
    private const val MIN_DIGITS = 2

    fun missingIn(text: String, sources: List<String>): List<String> {
        val held = sources.flatMap { FigureValues.allIn(it) }

        return text
            .lines()
            .flatMap { line ->
                FIGURE
                    .findAll(input = line)
                    .map { it.value.trimEnd('.', ',') }
                    .filter { figure ->
                        figure.count { it.isDigit() } >= MIN_DIGITS
                    }.filterNot { isBacked(it, line, text, sources, held) }
            }.distinct()
    }

    // A mark that is no value ("12.03.2026", a version) is backed where a note writes it so.
    private fun isBacked(
        figure: String,
        line: String,
        text: String,
        sources: List<String>,
        held: List<Double>
    ): Boolean {
        val value = FigureValues.valueOf(figure)
            ?: return sources.any {
                figure in it
            }

        return WorkedFigures.isAmong(
            value,
            held
        ) || WorkedFigures.isWorked(
            value,
            line,
            text,
            held
        )
    }
}
