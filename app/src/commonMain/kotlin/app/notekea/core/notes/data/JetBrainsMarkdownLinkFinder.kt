package app.notekea.core.notes.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.NoteLink

/** The JetBrains parser does not know wiki links, so it is used only to find code. */
class JetBrainsMarkdownLinkFinder : LinkFinder {
    private val codeRanges = MarkdownCodeRanges()

    override fun find(markdown: String): List<NoteLink> = linksIn(markdown, ::isNoteTarget)

    override fun findWithAttachments(markdown: String): List<NoteLink> = linksIn(
        markdown,
        {
            !hasScheme(it)
        }
    )

    private fun linksIn(markdown: String, isWanted: (String) -> Boolean): List<NoteLink> {
        val markdownLinks = MarkdownPatterns.MARKDOWN_LINK
            .findAll(input = markdown)
            .mapNotNull { markdownLinkOf(it) }
            .toList()

        val links = wikiLinksIn(markdown = markdown) + markdownLinks.filter { isWanted(it.target) }

        if (links.isEmpty()) return emptyList()
        val code = codeRanges.of(markdown)

        return links
            .filterNot { link ->
                code.any {
                    link.targetStart in it
                }
            }.sortedBy { it.targetStart }
    }

    private fun isNoteTarget(target: String): Boolean {
        val name = target.substringAfterLast(PATH_SEPARATOR)

        val isNote = target.endsWith(RelativePath.MARKDOWN_EXTENSION, true) ||
            (name.isNotEmpty() && EXTENSION_MARK !in name)

        return isNote && !hasScheme(target)
    }

    private fun hasScheme(target: String): Boolean = MarkdownPatterns.SCHEME.containsMatchIn(target)

    private fun wikiLinksIn(markdown: String): List<NoteLink> = MarkdownPatterns.WIKI_LINK
        .findAll(input = markdown)
        .mapNotNull { link ->
            val written = link.groups[MarkdownPatterns.TARGET_GROUP] ?: return@mapNotNull null

            val name = MarkdownPatterns.withoutTableEscape(MarkdownPatterns.noteOfTarget(written.value, true))

            linkOf(written.range.first, name, LinkKind.WIKI, MarkdownPatterns.isEmbed(link))
        }.toList()

    private fun markdownLinkOf(link: MatchResult): NoteLink? {
        val target = link.groups[MarkdownPatterns.MARKDOWN_TARGET_GROUP] ?: return null
        val written = target.value.trim()
        val address = MarkdownPatterns.destinationOf(written)
        val isAngle = written.startsWith(ANGLE_OPEN)

        val after = MarkdownPatterns.afterDestinationOf(written)
        val isTitled = after.isEmpty() || after.first() in TITLE_QUOTES

        val isAddress = isAngle || isTitled
        if (!isAddress) return null

        val start = target.range.first + target.value.indexOf(address)

        return linkOf(
            start,
            MarkdownPatterns.noteOfTarget(address),
            if (isAngle) LinkKind.MARKDOWN_ANGLE else LinkKind.MARKDOWN_ENCODED,
            MarkdownPatterns.isEmbed(link)
        )
    }

    private fun linkOf(start: Int, target: String, kind: LinkKind, isEmbed: Boolean): NoteLink? = target
        .takeIf { it.isNotEmpty() }
        ?.let {
            NoteLink(
                start,
                start + it.length,
                it,
                kind,
                isEmbed
            )
        }

    companion object {
        private const val EXTENSION_MARK = '.'
        private const val PATH_SEPARATOR = "/"
        private const val ANGLE_OPEN = "<"
        private const val TITLE_QUOTES = "\"'"
    }
}
