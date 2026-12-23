package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * How Notekea writes a file embed, as Obsidian does by default: `![[name.png]]` when exactly one non-note file in
 * [files] has that name, else its path; a width is kept as `|300`.
 */
class EmbedText(files: Collection<RelativePath>) {
    private val resolver = LinkResolver(emptyList(), files)

    /** The embed of [path] in the note [source]. */
    fun of(
        path: RelativePath,
        source: RelativePath,
        width: Int? = null
    ): String = wikiEmbed(resolver.wikiTarget(path, source), width)

    companion object {
        /** `![[target]]`, or `![[target|width]]` with a [width]. */
        fun wikiEmbed(target: String, width: Int?): String =
            MarkdownPatterns.WIKI_EMBED_OPEN + target + widthOption(width) + MarkdownSyntax.WIKI_LINK_CLOSE

        /** `|300`; empty for the image's own width. */
        fun widthOption(width: Int?): String = width?.let { MarkdownSyntax.LINK_LABEL_SEPARATOR + it }.orEmpty()
    }
}
