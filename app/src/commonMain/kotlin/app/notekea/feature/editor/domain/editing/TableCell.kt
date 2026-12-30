package app.notekea.feature.editor.domain.editing

data class TableCell(
    val row: Int,
    val column: Int,
    val start: Int,
    val end: Int
)
