package app.notekea.core.notes.data

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.NoteLink

/**
 * Uses the JetBrains parser only to find code, as it does not know wiki links. Markdown links count only without a URL
 * scheme and to a `.md` file or an extensionless name.
 */
class JetBrainsMarkdownLinkFinder : LinkFinder {
    private val codeRanges = MarkdownCodeRanges()

    override fun find(markdown: String): List<NoteLink> = linksIn(
        markdown,
        ::isNoteTarget
    )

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

        // Every Markdown kind is filtered: a web page in angle brackets is no more a note than one without them.
        val links = wikiLinksIn(markdown = markdown) + markdownLinks.filter { isWanted(it.target) }

        // The Markdown tree, which finds the code the links must not be in, is built only when there are links.
        if (links.isEmpty()) return emptyList()
        val code = codeRanges.of(markdown)

        return links
            .filterNot { link ->
                code.any {
                    link.targetStart in it
                }
            }.sortedBy { it.targetStart }
    }

    /** No URL scheme, and a `.md` file or a last segment with no extension (`[text](Note)`). */
    private fun isNoteTarget(target: String): Boolean {
        val name = target.substringAfterLast(PATH_SEPARATOR)

        val isNote = target.endsWith(RelativePath.MARKDOWN_EXTENSION, true) ||
            (name.isNotEmpty() && EXTENSION_MARK !in name)

        return isNote && !hasScheme(target)
    }

    private fun hasScheme(target: String): Boolean = MarkdownPatterns.SCHEME.containsMatchIn(target)

    // [[target]], [[target#heading]], [[target^block]], [[target|alias]], embeds too: the note's name alone, before
    // its heading or block; inside a table the alias's bar is escaped ([[target\|alias]]), and that backslash is not
    // part of the target. A link to a heading of its own note ([[#Steps]]) leads to no other.
    private fun wikiLinksIn(markdown: String): List<NoteLink> = MarkdownPatterns.WIKI_LINK
        .findAll(input = markdown)
        .mapNotNull { link ->
            val written = link.groups[MarkdownPatterns.TARGET_GROUP] ?: return@mapNotNull null

            val name = MarkdownPatterns.withoutTableEscape(
                MarkdownPatterns.noteOfTarget(
                    written.value,
                    true
                )
            )

            linkOf(written.range.first, name, LinkKind.WIKI, MarkdownPatterns.isEmbed(link))
        }.toList()

    // [text](<folder/Note name.md#heading>) or [text](folder/Note%20name.md#heading), with or without a title after
    // it ([text](Note.md "Title")): the address alone, before its heading. The text may hold escaped brackets
    // ([C\[1\]](<C[1].md>)), as the app writes for names a wiki link cannot hold.
    private fun markdownLinkOf(link: MatchResult): NoteLink? {
        val target = link.groups[MarkdownPatterns.MARKDOWN_TARGET_GROUP] ?: return null
        val written = target.value.trim()
        val address = MarkdownPatterns.destinationOf(written)
        val isAngle = written.startsWith(ANGLE_OPEN)

        // An address in angle brackets ends at its ">" (MARKDOWN_LINK has it closed); one without them ends at a
        // space, and only a title in quotes may follow it, as CommonMark reads a link.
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
