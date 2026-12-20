package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * How Notekea writes an embed of a file in a note, as Obsidian does by default: `![[name.png]]` when exactly one
 * file of the vault ([files], the vault's files other than notes) has that name, otherwise `![[folder/name.png]]`,
 * the rule of [LinkResolver.wikiTarget]; a `width` is kept as `|300`.
 */
class EmbedText(files: Collection<RelativePath>) {
    private val resolver = LinkResolver(notePaths = emptyList(), attachmentPaths = files)

    fun of(path: RelativePath, width: Int? = null): String {
        val target = resolver.wikiTarget(path = path)

        val size = width?.let {
            MarkdownSyntax.LINK_LABEL_SEPARATOR + it
        }.orEmpty()

        return MarkdownPatterns.WIKI_EMBED_OPEN + target + size +
            MarkdownSyntax.WIKI_LINK_CLOSE
    }

    companion object {
    }
}
