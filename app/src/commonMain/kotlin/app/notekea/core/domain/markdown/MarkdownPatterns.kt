package app.notekea.core.domain.markdown

/**
 * The links, embeds and inline code of a line, as Obsidian reads them, written once for every reader: the editor's
 * highlighting, its reading view, its embeds and pieces, and the finders. Links and embeds share their groups.
 */
object MarkdownPatterns {
    private const val WIKI_BODY = "\\[\\[([^\\]|\\n]+)(?:\\|([^\\]\\n]*))?]]"

    // A Markdown link's text, as CommonMark reads it: a backslash escapes the character after it (`[C\[1\]]`, as the
    // app writes a name a wiki link cannot hold), and a bracket inside comes with its pair (`[a [b] c]`), so a lone
    // `[` never opens a text that runs on into the next link. A closed wiki link opens no text: `[[Dune]](1965)` is a
    // wiki link and words after it, as Obsidian reads it, while `[[PDF] Annual report](…)` is a link.
    private const val TEXT_CHAR = "\\\\.|[^\\[\\]\\\\\\n]"
    private const val LINK_TEXT = "(?:$TEXT_CHAR|\\[(?:$TEXT_CHAR)*])*"
    private const val TEXT_BODY = "\\[(?!\\[[^\\]\\n]*]])($LINK_TEXT)]"

    // A Markdown link's target, with a title after it if any: in `<…>` any character but `>` and a line break
    // (`<Plan (v2.md>`), else no `<` first and one level of parentheses (`wiki/Dune_(novel)`), as CommonMark reads it.
    private const val TARGET_PARTS = "(?:[^()\\n]|\\([^()\\n]*\\))*"
    private const val LINK_TARGET = "<[^>\\n]*>$TARGET_PARTS|(?!<)$TARGET_PARTS"
    private const val MARKDOWN_BODY = "$TEXT_BODY\\(($LINK_TARGET)\\)"

    /** What a wiki link's target cannot hold, read as its heading, block or label: `#`, `^` and `|`. */
    const val LINK_BREAKER_CHARS = "#^|"
    val LINK_BREAKERS = Regex(pattern = "[$LINK_BREAKER_CHARS]")

    /** What a wiki link's name cannot hold at all: [LINK_BREAKER_CHARS] and the brackets that close or open it. */
    const val LINK_NAME_BREAKERS = "$LINK_BREAKER_CHARS[]"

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
    val WEB_LINK = Regex(pattern = "$TEXT_BODY\\((https?://(?:[^()\\s]|\\([^()\\s]*\\))+)\\)")

    /** A Markdown embed alone (`![alt](path)`), with the groups of [MARKDOWN_LINK]. */
    val MARKDOWN_EMBED = Regex(pattern = "(!)$MARKDOWN_BODY")

    private const val EMBED_SIZE_PATTERN = "\\s*(\\d{1,5})(?:x\\d{1,5})?\\s*"

    /** An embed's size as Obsidian reads it past the `|` (`![[map.png|300]]`, `300x200`): group 1 holds the width. */
    val EMBED_SIZE = Regex(pattern = EMBED_SIZE_PATTERN)

    /** An embed's size at the end of a Markdown embed's text (`![Map|300](map.png)`), its `|` with it. */
    val EMBED_SIZE_AFTER_TEXT = Regex(pattern = "\\|$EMBED_SIZE_PATTERN$")

    /** An Obsidian comment, `%%` to `%%`, across lines too: words a note keeps that no reading of it shows. */
    val COMMENT = Regex(pattern = "(?s)%%.*?%%")

    /** A pattern for code of one backtick, in a line, whose text opens with [opening]: `` `find_notes(…)` ``. */
    fun codeOpeningWith(opening: String): String = "`(?:$opening)[^`\\n]*`"

    /** A pattern for [text] written plain or as code of one backtick: `` `?(?:read …)`? ``. */
    fun plainOrCode(text: String): String = "`?(?:$text)`?"

    private const val LINK_PATTERN = "!?(?:$WIKI_BODY|$MARKDOWN_BODY)"

    /** Any link or embed, wiki or Markdown. */
    val LINK = Regex(pattern = LINK_PATTERN)

    /**
     * A link or embed ([LINK]), else what one of the patterns [others] finds, the first that starts at a place taken:
     * a URL or a `#` inside a link is the link's.
     */
    fun linkOr(others: List<String>, options: Set<RegexOption> = emptySet()): Regex = Regex(
        pattern = (listOf(LINK_PATTERN) + others).joinToString(separator = "|"),
        options = options
    )

    /** A line of links and embeds alone, with what the pattern [joiner] finds between and after them. */
    fun linksAlone(joiner: String): Regex = Regex(pattern = "^(?:$LINK_PATTERN(?:$joiner)*)+\\s*$")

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

    /**
     * [written] without the wiki link around it when it is one whole (`[[Arepas]]`, `[[Arepas|mine]]`, `![[a.png]]`):
     * its target as written; any other text as it is. For a name a model writes as a link.
     */
    fun targetOf(written: String): String = WIKI_LINK
        .matchEntire(input = written.trim())
        ?.groupValues
        ?.get(TARGET_GROUP)
        ?: written

    /**
     * A [WIKI_LINK] match's target and label, or null for none, as a table writes them too: `[[A\|b]]` is `A` and
     * `b`, its escaped pipe read as the label's separator; a label's own `\|` is a pipe.
     */
    fun wikiPartsOf(link: MatchResult): Pair<String, String?> {
        val target = link.groupValues[TARGET_GROUP]
        val label = link.groups[LABEL_GROUP]?.value ?: return target to null

        return withoutTableEscape(target = target) to label.replace(
            oldValue = MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED,
            newValue = MarkdownSyntax.LINK_LABEL_SEPARATOR
        )
    }

    /** A wiki link's [target] without the backslash a table writes before its pipe: `A\` of `[[A\|b]]` is `A`. */
    fun withoutTableEscape(target: String): String = target.removeSuffix(suffix = TABLE_ESCAPE)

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

    /**
     * What follows a Markdown link's address in its [target]: a title (`"Deal"`), or nothing; past the `>` of an
     * address in angle brackets, else past the address itself.
     */
    fun afterDestinationOf(target: String): String {
        val trimmed = target.trim()

        val end = if (trimmed.startsWith(prefix = DESTINATION_OPEN)) {
            DESTINATION_CLOSE
        } else {
            destinationOf(target = trimmed)
        }

        return trimmed.substringAfter(delimiter = end).trim()
    }

    /** [written] without the `<` and `>` around it, as an autolink or an address in angle brackets is written. */
    fun unbracketed(written: String): String =
        written.removeSurrounding(prefix = DESTINATION_OPEN, suffix = DESTINATION_CLOSE)

    /** Whether [written] is an address in angle brackets (`<a b.pdf>`). */
    fun isBracketed(written: String): Boolean = unbracketed(written = written) != written

    /**
     * The note a link's [target] names, without its heading or block (`Arepas#Steps` and `Arepas#^dough` are
     * `Arepas`); empty for a place in the link's own note (`#Steps`). With [isBareBlockCut], a block written with no
     * `#` before it (`Arepas^dough`) goes too, as a wiki link may be written.
     */
    fun noteOfTarget(target: String, isBareBlockCut: Boolean = false): String {
        val note = target.substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
        if (!isBareBlockCut) return note
        return note.substringBefore(delimiter = MarkdownSyntax.BLOCK_ANCHOR_CHAR)
    }

    /** What a link's [target] points to inside its note, after the first `#`: `Steps`, `^dough`, `A#B`; or empty. */
    fun anchorOfTarget(target: String): String = target.substringAfter(
        delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR,
        missingDelimiterValue = ""
    )

    /** The headings an [anchor] goes through, outermost first: `Plan#Steps` is `Plan`, then `Steps`. */
    fun headingsOfAnchor(anchor: String): List<String> =
        anchor.split(MarkdownSyntax.HEADING_ANCHOR_CHAR)

    /** Whether [anchor] names a block (`^dough`), and that block's id. */
    fun blockOfAnchor(anchor: String): String? = anchor
        .takeIf { it.startsWith(char = MarkdownSyntax.BLOCK_ANCHOR_CHAR) }
        ?.drop(n = 1)

    /** Whether a link's [target] is a place in the link's own note (`#Steps`), naming no other note. */
    fun isOwnNoteTarget(target: String): Boolean =
        target.startsWith(char = MarkdownSyntax.HEADING_ANCHOR_CHAR)

    private const val DESTINATION_OPEN = "<"
    private const val DESTINATION_CLOSE = ">"

    /** The groups of [WIKI_LINK] and [WIKI_EMBED]: the embed's `!`, the target, the label. */
    // The backslash before an escaped pipe ([MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED]).
    private val TABLE_ESCAPE = MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED.removeSuffix(
        suffix = MarkdownSyntax.LINK_LABEL_SEPARATOR
    )

    const val EMBED_GROUP = 1
    const val TARGET_GROUP = 2
    const val LABEL_GROUP = 3

    /** The groups of [MARKDOWN_LINK] and [MARKDOWN_EMBED] past the `!`: the text, the target. */
    const val TEXT_GROUP = 2
    const val MARKDOWN_TARGET_GROUP = 3

    /** The groups of [WEB_LINK]: the text, the address. */
    const val WEB_TEXT_GROUP = 1
    const val WEB_ADDRESS_GROUP = 2

    /** Inline code in a line: a run of backticks, its text, the same run again. Group 1 holds the run, 2 the text. */
    val INLINE_CODE = codeSpanOf(isLineBreakCrossed = false)

    // A code span as the Markdown parser reads one: its text may cross one line break, never a blank line.
    private val CODE_SPAN = codeSpanOf(isLineBreakCrossed = true)

    private fun codeSpanOf(isLineBreakCrossed: Boolean): Regex {
        val text = if (isLineBreakCrossed) "(?:[^\\n]|\\n(?![ \\t]*(?:\\n|$)))+?" else ".+?"
        return Regex(pattern = "(`+)($text)\\1")
    }

    /**
     * A code span's text as the parser hands the span over, across a line break too (`` `git⏎status` ``), without the
     * run of backticks at either end; [span] as it is when it is no code span.
     */
    fun codeOf(span: String): String = CODE_SPAN
        .matchEntire(input = span)
        ?.groupValues
        ?.get(index = 2) ?: span

    /** Whether [text] opens with code's backtick. */
    fun opensCode(text: String): Boolean = text.startsWith(prefix = MarkdownSyntax.INLINE_CODE)
}
