package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.TitleAsFileName

/** One rule for plan checks and writer, so a later step finds a new note where it is written. */
object NoteFileName {
    private const val UNTITLED = "Untitled"

    fun of(title: String?): String = TitleAsFileName.of(title.orEmpty(), StringPatterns.EMPTY).ifEmpty { UNTITLED }

    fun pathIn(title: String?, folder: RelativePath?): RelativePath =
        (folder ?: RelativePath.ROOT).child(of(title) + RelativePath.MARKDOWN_EXTENSION)

    fun indexIn(folder: RelativePath): RelativePath = folder.child(folder.name + RelativePath.MARKDOWN_EXTENSION)

    /** The rename adds ".md" itself, so "Ideas.md" must not become "Ideas.md.md". */
    fun renamed(title: String): String {
        return of(RelativePath.withoutMarkdownExtension(title.trim()))
    }
}
