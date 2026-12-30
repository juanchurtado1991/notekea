package app.notekea.editor.domain

data class TableCell(
    val row: Int,
    val column: Int,
    val start: Int,
    val end: Int
)
