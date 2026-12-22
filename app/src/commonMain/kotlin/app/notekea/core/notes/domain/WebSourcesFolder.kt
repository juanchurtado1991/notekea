package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.LineMarks

/** The folder of clipped web pages, which the tree offers to update. */
object WebSourcesFolder {
    val PATH = RelativePath("web sources")

    private const val ORIGINAL_TITLE = "Original text"

    /** Above it are the notes a model wrote about the page. */
    const val ORIGINAL_HEADING = "## $ORIGINAL_TITLE"

    /** Where a clip's own text starts in [body], at [ORIGINAL_HEADING] as a heading reads; null for no clip. */
    fun originalStartIn(body: String): Int? = LineMarks.headingLineIn(body, ORIGINAL_HEADING)?.first

    /** Whether [path] is the folder itself, in any case, so an older "Web sources" counts too. */
    fun isItself(path: RelativePath): Boolean = path.value.equals(
        PATH.value,
        true
    )

    fun holds(path: RelativePath): Boolean = path.isWithinIgnoringCase(PATH)
}
