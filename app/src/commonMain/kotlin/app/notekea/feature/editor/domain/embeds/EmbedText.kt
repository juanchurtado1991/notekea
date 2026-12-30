package app.notekea.feature.editor.domain.embeds

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.attachments.AttachmentFolder
import app.notekea.core.notes.domain.links.LinkResolver

class EmbedText(files: Collection<RelativePath>, attachmentFolder: AttachmentFolder = AttachmentFolder()) {
    private val resolver = LinkResolver(emptyList(), files, attachmentFolder)

    fun of(
        path: RelativePath,
        source: RelativePath,
        width: Int? = null,
        caption: String? = null
    ): String = MarkdownPatterns.WIKI_EMBED_OPEN + resolver.wikiTarget(path, source) + captionOption(caption) +
        widthOption(width) + MarkdownSyntax.WIKI_LINK_CLOSE

    private fun captionOption(caption: String?): String = caption
        ?.replace(BRACKETS, StringPatterns.SPACE)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { MarkdownSyntax.LINK_LABEL_SEPARATOR + it }
        .orEmpty()

    companion object {
        private val BRACKETS = Regex("[\\[\\]|]")

        fun widthOption(width: Int?): String = width?.let { MarkdownSyntax.LINK_LABEL_SEPARATOR + it }.orEmpty()
    }
}
