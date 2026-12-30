package app.notekea.core.common.figures

/** One-digit numbers and sums of copied figures are left out, so a right total is not taken as made up. */
internal object BackedFigures {
    private const val MIN_DIGITS = 2

    fun missingIn(text: String, sources: List<String>): List<String> {
        val held = sources.flatMap { FigureValues.readingsIn(it) }

        return text
            .lines()
            .flatMap { line ->
                FigureValues
                    .writtenIn(line)
                    .filter { figure ->
                        figure.count { it.isDigit() } >= MIN_DIGITS
                    }.filterNot { isBacked(it, line, text, sources, held) }
            }.distinct()
    }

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

        return WorkedFigures.isAmong(value, held) || WorkedFigures.isWorked(
            value,
            line,
            text,
            held
        )
    }
}
