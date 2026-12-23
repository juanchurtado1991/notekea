package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.LineMarks

/** The folder of clipped web pages, which the tree offers to update. */
object WebSourcesFolder {
    val PATH = RelativePath("web sources")

    private const val ORIGINAL_TITLE = "Original text"

    /** Above it are the notes a model wrote about the page. */
    const val ORIGINAL_HEADING = "## $ORIGINAL_TITLE"

    private const val VIDEOS_TITLE = "Videos"

    /** Above a clip's videos. */
    const val VIDEOS_HEADING = "## $VIDEOS_TITLE"

    private const val PAGES_TITLE = "Pages"

    /** Above the pages a clipped section links. */
    const val PAGES_HEADING = "## $PAGES_TITLE"

    /** The titles the app writes in every clip, which say nothing of what is under them. */
    val OWN_TITLES = setOf(ORIGINAL_TITLE, VIDEOS_TITLE, PAGES_TITLE)

    /** Where a clip's own text starts in [body], at [ORIGINAL_HEADING] as a heading reads; null for no clip. */
    fun originalStartIn(body: String): Int? = LineMarks.headingLineIn(body, ORIGINAL_HEADING)?.first

    /** Whether [path] is the folder itself, in any case, so an older "Web sources" counts too. */
    fun isItself(path: RelativePath): Boolean = path.insideNamed(PATH)?.isEmpty() == true

    fun holds(path: RelativePath): Boolean = path.isWithinNamed(PATH)
}
