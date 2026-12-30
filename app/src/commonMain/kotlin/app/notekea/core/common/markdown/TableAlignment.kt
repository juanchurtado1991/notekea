package app.notekea.core.common.markdown

enum class TableAlignment(val mark: String) {
    NONE("---"),
    LEFT(":--"),
    CENTER(":-:"),
    RIGHT("--:");

    companion object {
        private const val SIDE = ':'
        private val DELIMITER = Regex(":?-+:?")

        fun ofRow(delimiterRow: String): List<TableAlignment> = delimiterRow
            .trim()
            .removeSurrounding(delimiter = MarkdownSyntax.TABLE_COLUMN)
            .split(MarkdownSyntax.TABLE_COLUMN)
            .map {
                of(it) ?: NONE
            }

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
