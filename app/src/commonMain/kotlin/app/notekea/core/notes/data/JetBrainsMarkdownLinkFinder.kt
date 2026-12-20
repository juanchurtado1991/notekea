package app.notekea.core.notes.data

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.NoteLink

/**
 * [LinkFinder] that uses the JetBrains Markdown parser only to know where code is ([MarkdownCodeRanges]), since it
 * does not know Obsidian's `[[wiki links]]`, and finds the links themselves with patterns. Markdown links count only
 * when they have no URL scheme, so web pages are never rewritten, and lead to a `.md` file or a name with no extension.
 */
class JetBrainsMarkdownLinkFinder : LinkFinder {
    private val codeRanges = MarkdownCodeRanges()

    override fun find(markdown: String): List<NoteLink> = linksIn(
        markdown = markdown,
        isWanted = ::isNoteTarget
    )

    override fun findWithAttachments(markdown: String): List<NoteLink> = linksIn(
        markdown = markdown,
        isWanted = {
            !hasScheme(target = it)
        }
    )

    private fun linksIn(markdown: String, isWanted: (String) -> Boolean): List<NoteLink> {
        val markdownLinks = MarkdownPatterns.MARKDOWN_LINK
            .findAll(input = markdown)
            .mapNotNull {
                it.groups[MarkdownPatterns.MARKDOWN_TARGET_GROUP]
            }
            .mapNotNull { markdownLinkOf(target = it) }
            .toList()

        // Every Markdown kind is filtered: a web page in angle brackets is no more a note than one without them.
        val links = wikiLinksIn(markdown = markdown) + markdownLinks.filter { isWanted(it.target) }

        // The Markdown tree, which finds the code the links must not be in, is built only when there are links.
        if (links.isEmpty()) return emptyList()
        val code = codeRanges.of(markdown = markdown)

        return links.filterNot { link ->
            code.any {
                link.targetStart in it
            }
        }.sortedBy { it.targetStart }
    }

    /** A link to a note: no URL scheme, and a `.md` file or a last segment with no extension (`[text](Note)`). */
    private fun isNoteTarget(target: String): Boolean {
        val name = target.substringAfterLast(delimiter = PATH_SEPARATOR)

        val isNote = target.endsWith(
            suffix = MARKDOWN_EXTENSION,
            ignoreCase = true
        ) ||
            (name.isNotEmpty() && EXTENSION_MARK !in name)

        return isNote && !hasScheme(target = target)
    }

    private fun hasScheme(target: String): Boolean = SCHEME.containsMatchIn(input = target)

    // [[target]], [[target#heading]], [[target^block]], [[target|alias]], embeds too: the note's name alone, before
    // its heading or block; inside a table the alias's bar is escaped ([[target\|alias]]), and that backslash is not
    // part of the target. A link to a heading of its own note ([[#Steps]]) leads to no other.
    private fun wikiLinksIn(markdown: String): List<NoteLink> = MarkdownPatterns.WIKI_LINK
        .findAll(input = markdown)
        .mapNotNull {
            it.groups[MarkdownPatterns.TARGET_GROUP]
        }
        .mapNotNull { written ->
            val name = written
                .value
                .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
                .substringBefore(delimiter = MarkdownSyntax.BLOCK_ANCHOR_CHAR)
                .removeSuffix(suffix = ESCAPE)

            linkOf(start = written.range.first, target = name, kind = LinkKind.WIKI)
        }
        .toList()

    // [text](<folder/Note name.md#heading>) or [text](folder/Note%20name.md#heading), with or without a title after
    // it ([text](Note.md "Title")): the address alone, before its heading. The text may hold escaped brackets
    // ([C\[1\]](<C[1].md>)), as the app writes for names a wiki link cannot hold.
    private fun markdownLinkOf(target: MatchGroup): NoteLink? {
        val written = target.value.trim()
        val address = MarkdownPatterns.destinationOf(target = written)
        val isAngle = written.startsWith(prefix = ANGLE_OPEN)

        // An address in angle brackets ends at its ">"; one without them ends at a space, and only a title in quotes
        // may follow it, as CommonMark reads a link.
        val after = written.substringAfter(delimiter = if (isAngle) ANGLE_CLOSE else address).trim()
        val isTitled = after.isEmpty() || after.first() in TITLE_QUOTES
        val isClosed = !isAngle || ANGLE_CLOSE in written

        val isAddress = isClosed && (isAngle || isTitled)
        if (!isAddress) return null

        val start = target.range.first + target.value.indexOf(string = address)

        return linkOf(
            start = start,
            target = address.substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR),
            kind = if (isAngle) LinkKind.MARKDOWN_ANGLE else LinkKind.MARKDOWN_ENCODED
        )
    }

    private fun linkOf(start: Int, target: String, kind: LinkKind): NoteLink? = target
        .takeIf { it.isNotEmpty() }
        ?.let {
            NoteLink(
                targetStart = start,
                targetEnd = start + it.length,
                target = it,
                kind = kind
            )
        }

    companion object {
        private const val EXTENSION_MARK = '.'
        private const val MARKDOWN_EXTENSION = ".md"
        private const val PATH_SEPARATOR = "/"
        private const val ANGLE_OPEN = "<"
        private const val ANGLE_CLOSE = ">"
        private const val TITLE_QUOTES = "\"'"
        private const val ESCAPE = "\\"

        // https://, mailto:, obsidian:// and the like: a link that leaves the vault.
        private val SCHEME = Regex(pattern = """^[A-Za-z][A-Za-z0-9+.-]*:""")
    }
}
