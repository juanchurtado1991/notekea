package app.notekea.query.domain

/** A column of the board: the notes whose grouped property is [value], or that have none when it is null. */
data class BoardColumn(
    val value: String?,
    val cards: List<BoardCard>
)
