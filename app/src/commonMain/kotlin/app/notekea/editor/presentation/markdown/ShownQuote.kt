package app.notekea.editor.presentation.markdown

import app.notekea.core.domain.markdown.CalloutHeader

/**
 * The lines of one quote of the text the field shows, from [start] to [end] (exclusive) in the note. A callout's says
 * its [header] and where its icon goes ([iconAt]); [isTitled] is false while its line has no title of its own.
 */
data class ShownQuote(
    val start: Int,
    val end: Int,
    val header: CalloutHeader? = null,
    val iconAt: Int = start,
    val isTitled: Boolean = true
)
