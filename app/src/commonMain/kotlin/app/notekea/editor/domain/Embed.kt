package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink

/**
 * A file or note shown inside a note: [target] as written (decoded for a Markdown link), [width] as asked (`|300`),
 * [label] its alt text or caption; [isOwnLine] means nothing else is on its line, so it can show as a block.
 */
data class Embed(
    val range: IntRange,
    val target: String,
    val kind: EmbedKind,
    val isOwnLine: Boolean,
    val label: String? = null,
    val width: Int? = null
) {
    /** The one of [files] it shows in [note], as a link to it there opens and a rename follows; null for none. */
    fun fileAmong(files: LinkResolver, note: RelativePath): RelativePath? {
        val name = MarkdownPatterns.noteOfTarget(target).trim()
        val linkKind = if (kind == EmbedKind.MARKDOWN) LinkKind.MARKDOWN_ANGLE else LinkKind.WIKI
        return files.resolve(NoteLink(0, name.length, name, linkKind), note)?.target
    }
}
