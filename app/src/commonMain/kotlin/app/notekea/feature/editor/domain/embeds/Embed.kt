package app.notekea.feature.editor.domain.embeds

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink

data class Embed(
    val range: IntRange,
    val target: String,
    val kind: EmbedKind,
    val isOwnLine: Boolean,
    val label: String? = null,
    val width: Int? = null
) {
    fun fileAmong(files: LinkResolver, note: RelativePath): RelativePath? {
        val name = MarkdownPatterns.noteOfTarget(target).trim()
        val linkKind = if (kind == EmbedKind.MARKDOWN) LinkKind.MARKDOWN_ANGLE else LinkKind.WIKI
        return files.resolve(NoteLink(0, name.length, name, linkKind, true), note)?.target
    }
}
