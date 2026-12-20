package app.notekea.core.domain.markdown

/**
 * The links, embeds and inline code of a line, as Obsidian reads them, written once for every reader: the editor's
 * highlighting, its reading view, its embeds and pieces, and the finders. Links and embeds share their groups.
 */
object MarkdownPatterns {
    private const val WIKI_BODY = "\\[\\[([^\\]|\\n]+)(?:\\|([^\\]\\n]*))?]]"

    // A Markdown link's text: a backslash escapes the character after it (`[C\[1\]]`, as the app writes a name a wiki
    // link cannot hold), as CommonMark reads it.
    private const val LINK_TEXT = "(?:\\\\.|[^\\]\\\\\\n])*"
    private const val MARKDOWN_BODY = "\\[($LINK_TEXT)]\\(((?:[^()\\n]|\\([^()\\n]*\\))*)\\)"

    /** What makes a link an embed: the `!` before it. */
    const val EMBED_MARK = "!"
    const val EMBED_MARK_CHAR = '!'

    /** How a wiki embed opens: `![[`. */
    const val WIKI_EMBED_OPEN = EMBED_MARK + MarkdownSyntax.WIKI_LINK_OPEN

    /**
     * A wiki link or embed: `[[target]]`, `[[target|label]]`, `![[file|300]]`. Group 1 holds the embed's `!` (empty
     * for a link), 2 the target (never empty, no `|`) and 3 what follows the first `|`, or null without one.
     */
    val WIKI_LINK = Regex(pattern = "(!?)$WIKI_BODY")

    /** A wiki embed alone (`![[file]]`), with the groups of [WIKI_LINK]. */
    val WIKI_EMBED = Regex(pattern = "(!)$WIKI_BODY")

    /**
     * A Markdown link or embed: `[text](target)`, `![alt](path)`. Group 1 holds the embed's `!`, 2 the text and 3 the
     * target, which may hold one level of parentheses (`wiki/Dune_(novel)`), as CommonMark reads it.
     */
    val MARKDOWN_LINK = Regex(pattern = "(!?)$MARKDOWN_BODY")

    /**
     * A Markdown link to a web page, `[text](https://…)`, read as [MARKDOWN_LINK]: group 1 holds the text, 2 the
     * address, which has no space and one level of parentheses at most (`wiki/Ocimum_(planta)`).
     */
    val WEB_LINK = Regex(pattern = "\\[($LINK_TEXT)]\\((https?://(?:[^()\\s]|\\([^()\\s]*\\))+)\\)")

    /** A Markdown embed alone (`![alt](path)`), with the groups of [MARKDOWN_LINK]. */
    val MARKDOWN_EMBED = Regex(pattern = "(!)$MARKDOWN_BODY")

    /**
     * Any link or embed, wiki or Markdown, as a pattern to build on ([LINK] alone): for the readers that take links
     * out of a text or look for a line of links alone.
     */
    const val LINK_PATTERN = "!?(?:$WIKI_BODY|$MARKDOWN_BODY)"
    val LINK = Regex(pattern = LINK_PATTERN)

    /**
     * [text] with each link as it reads: a wiki link's label, or its target without one (`[[Note|]]` too); a Markdown
     * link's text. An embed's `!` goes with it.
     */
    fun withLinksShown(text: String): String = text
        .replace(regex = WIKI_LINK) { link ->
            link.groupValues[LABEL_GROUP].ifEmpty {
                link.groupValues[TARGET_GROUP]
            }
        }
        .replace(regex = MARKDOWN_LINK) {
            it.groupValues[TEXT_GROUP]
        }

    /**
     * The notes the wiki links of [text] name, as written: each target before its heading (`#`), trimmed; a link to
     * a heading of its own note (`[[#Steps]]`) names none.
     */
    fun notesLinkedIn(text: String): Sequence<String> = WIKI_LINK
        .findAll(input = text)
        .map {
            it
                .groupValues[TARGET_GROUP]
                .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
                .trim()
        }
        .filter { it.isNotEmpty() }

    /** The addresses the Markdown links and embeds of [text] lead to ([destinationOf]). */
    fun destinationsIn(text: String): Sequence<String> = MARKDOWN_LINK
        .findAll(input = text)
        .map { destinationOf(target = it.groupValues[MARKDOWN_TARGET_GROUP]) }

    /**
     * [line] with what is not prose blanked, every other character where it was: inline code, wiki links, a Markdown
     * link's target (its text is prose) and a web address, whose `#anchor` and digits are no tag nor date.
     */
    fun proseOf(line: String): String {
        val text = line.toCharArray()

        val blank = { range: IntRange ->
            range.forEach { text[it] = ' ' }
        }

        INLINE_CODE.findAll(input = line).forEach { blank(it.range) }
        WIKI_LINK.findAll(input = line).forEach { blank(it.range) }
        ADDRESS.findAll(input = line).forEach { blank(it.range) }

        MARKDOWN_LINK.findAll(input = line).forEach { link ->
            val textEnd = link.groups[TEXT_GROUP]?.range?.last ?: return@forEach
            blank(textEnd + 1..link.range.last)
        }

        return text.concatToString()
    }

    private val ADDRESS = Regex(pattern = "https?://\\S+")

    /** A Markdown link's [target] as an address: without the `<>` around it or a title after it (`a.pdf "Deal"`). */
    fun destinationOf(target: String): String {
        val trimmed = target.trim()
        val isBracketed = trimmed.startsWith(prefix = DESTINATION_OPEN)

        return if (isBracketed) {
            trimmed.drop(n = 1).substringBefore(delimiter = DESTINATION_CLOSE)
        } else {
            trimmed.substringBefore(delimiter = ' ')
        }
    }

    private const val DESTINATION_OPEN = "<"
    private const val DESTINATION_CLOSE = ">"

    /** The groups of [WIKI_LINK] and [WIKI_EMBED]: the embed's `!`, the target, the label. */
    const val EMBED_GROUP = 1
    const val TARGET_GROUP = 2
    const val LABEL_GROUP = 3

    /** The groups of [MARKDOWN_LINK] and [MARKDOWN_EMBED] past the `!`: the text, the target. */
    const val TEXT_GROUP = 2
    const val MARKDOWN_TARGET_GROUP = 3

    /** The groups of [WEB_LINK]: the text, the address. */
    const val WEB_TEXT_GROUP = 1
    const val WEB_ADDRESS_GROUP = 2

    /** Inline code: a run of backticks, its text and the same run again. Group 1 holds the run, 2 the text. */
    val INLINE_CODE = Regex(pattern = "(`+)(.+?)\\1")
}
