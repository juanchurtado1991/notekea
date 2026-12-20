package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.LineMarks

/** The folder the clipped web pages are kept in (4.4), known to the tree too, which offers to update what it holds. */
object WebSourcesFolder {
    val PATH = RelativePath(value = "web sources")

    private const val ORIGINAL_LEVEL = 2
    private const val ORIGINAL_TITLE = "Original text"

    /** The heading a clipped page's own text is kept under; above it are the notes a model wrote about the page. */
    const val ORIGINAL_HEADING = "## $ORIGINAL_TITLE"

    /**
     * Where a clip's own text starts in its [body], at [ORIGINAL_HEADING] opening a line as a heading reads (a tab or
     * spaces after `##`, closing `#`s); null for no clip. "### Original text", "## Original text of the law" are not.
     */
    fun originalStartIn(body: String): Int? {
        var start = 0

        body.split('\n').forEach { line ->
            val marks = LineMarks.of(line = line)
            val isOpening = marks.indent.isEmpty() && marks.quoteDepth == 0

            val isOriginal =
                marks.headingLevel == ORIGINAL_LEVEL && marks.headingTitle == ORIGINAL_TITLE

            if (isOpening && isOriginal) return start
            start += line.length + 1
        }

        return null
    }

    /** Whether [path] is the folder itself, in a vault's "Web sources" too, as it was named before 2026-12-14. */
    fun isItself(path: RelativePath): Boolean = path.value.equals(
        other = PATH.value,
        ignoreCase = true
    )

    /** Whether [path] is the folder itself or something inside it. */
    fun holds(path: RelativePath): Boolean = path.isWithinIgnoringCase(folder = PATH)
}
