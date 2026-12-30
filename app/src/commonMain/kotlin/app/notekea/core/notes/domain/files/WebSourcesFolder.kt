package app.notekea.core.notes.domain.files

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks

object WebSourcesFolder {
    val PATH = RelativePath("web sources")

    private const val ORIGINAL_TITLE = "Original text"

    const val ORIGINAL_HEADING = "## $ORIGINAL_TITLE"

    private const val VIDEOS_TITLE = "Videos"

    const val VIDEOS_HEADING = "## $VIDEOS_TITLE"

    private const val PAGES_TITLE = "Pages"

    const val PAGES_HEADING = "## $PAGES_TITLE"

    val OWN_TITLES = setOf(ORIGINAL_TITLE, VIDEOS_TITLE, PAGES_TITLE)

    fun originalStartIn(body: String): Int? = LineMarks.headingLineIn(body, ORIGINAL_HEADING)?.first

    fun isItself(path: RelativePath): Boolean = path.insideNamed(PATH)?.isEmpty() == true

    fun holds(path: RelativePath): Boolean = path.isWithinNamed(PATH)
}
