package app.notekea.core.domain.markdown

/** [mark] is how Notekea writes it. */
enum class TableAlignment(val mark: String) {
    NONE("---"),
    LEFT(":--"),
    CENTER(":-:"),
    RIGHT("--:");

    companion object {
        private const val SIDE = ':'
        private val DELIMITER = Regex(":?-+:?")

        /**
         * How each column lines up, as [delimiterRow] says (`| --- | :-: |`, outer pipes or not); a non-delimiter cell
         * is [NONE].
         */
        fun ofRow(delimiterRow: String): List<TableAlignment> = delimiterRow
            .trim()
            .removeSurrounding(delimiter = MarkdownSyntax.TABLE_COLUMN)
            .split(MarkdownSyntax.TABLE_COLUMN)
            .map {
                of(it) ?: NONE
            }

        /** `---`, `:--`, `:-:` or `--:`; null if [delimiterCell] is not one. */
        fun of(delimiterCell: String): TableAlignment? {
            val cell = delimiterCell.trim()

            if (!DELIMITER.matches(cell)) return null

            val isLeft = cell.startsWith(SIDE)
            val isRight = cell.endsWith(SIDE)

            return when {
                isLeft && isRight -> CENTER
                isLeft -> LEFT
                isRight -> RIGHT
                else -> NONE
            }
        }
    }
}
