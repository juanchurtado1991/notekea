package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.AttachmentFolder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * How Notekea writes a file embed, as Obsidian does by default: `![[name.png]]` when exactly one non-note file in
 * [files] has that name, else `![[folder/name.png]]`; a caption and a width follow it, `|The dough|300`.
 */
class EmbedText(files: Collection<RelativePath>, attachmentFolder: AttachmentFolder = AttachmentFolder()) {
    private val resolver = LinkResolver(emptyList(), files, attachmentFolder)

    /** The embed of [path] in the note [source]. */
    fun of(
        path: RelativePath,
        source: RelativePath,
        width: Int? = null,
        caption: String? = null
    ): String = MarkdownPatterns.WIKI_EMBED_OPEN + resolver.wikiTarget(path, source) + captionOption(caption) +
        widthOption(width) + MarkdownSyntax.WIKI_LINK_CLOSE

    // What would end the embed or its caption early is left out of it.
    private fun captionOption(caption: String?): String = caption
        ?.replace(BRACKETS, StringPatterns.SPACE)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { MarkdownSyntax.LINK_LABEL_SEPARATOR + it }
        .orEmpty()

    companion object {
        private val BRACKETS = Regex("[\\[\\]|]")

        /** `|300`; empty for the image's own width. */
        fun widthOption(width: Int?): String = width?.let { MarkdownSyntax.LINK_LABEL_SEPARATOR + it }.orEmpty()
    }
}
