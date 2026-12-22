package app.notekea.documents.presentation

import app.notekea.documents.domain.PageMark

/**
 * The requested passage: [range] of the document's text, the PDF [page] it is on (from 0) and its [marks] there;
 * [count] tells a repeated request apart.
 */
data class ShownPassage(
    val range: IntRange,
    val marks: List<PageMark>,
    val count: Int,
    val page: Int?
)
