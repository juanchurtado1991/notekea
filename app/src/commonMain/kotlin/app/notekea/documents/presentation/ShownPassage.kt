package app.notekea.documents.presentation

import app.notekea.documents.domain.PageMark

data class ShownPassage(
    val range: IntRange,
    val marks: List<PageMark>,
    val count: Int,
    val page: Int?
)
