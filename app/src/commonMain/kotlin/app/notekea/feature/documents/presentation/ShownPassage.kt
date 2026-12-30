package app.notekea.feature.documents.presentation

import app.notekea.feature.documents.domain.PageMark

data class ShownPassage(
    val range: IntRange,
    val marks: List<PageMark>,
    val count: Int,
    val page: Int?
)
