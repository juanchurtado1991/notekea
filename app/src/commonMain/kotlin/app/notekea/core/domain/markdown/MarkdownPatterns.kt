package app.notekea.core.domain.markdown

/**
 * Links, embeds and inline code as Obsidian reads them, shared by every reader. Links and embeds share their groups.
 */
object MarkdownPatterns {
    private const val WIKI_BODY = "\\[\\[([^\\]|\\n]+)(?:\\|([^\\]\\n]*))?]]"

    // A Markdown link's text, as CommonMark reads it: a backslash escapes the character after it (`[C\[1\]]`, as the
    // app writes a name a wiki link cannot hold), and a bracket inside comes with its pair (`[a [b] c]`), so a lone
    // `[` never opens a text that runs on into the next link. A closed wiki link opens no text: `[[Dune]](1965)` is a
    // wiki link and words after it, as Obsidian reads it, while `[[PDF] Annual report](…)` is a link.
    //
    // Possessive (`++`, `*+`), as what a link holds never holds its end: a group repeated for every character of a long
    // one, such as a picture written whole in its address, would overflow the stack.
    private const val TEXT_PART = "\\\\.|[^\\[\\]\\\\\\n]++"
    private const val LINK_TEXT = "(?:$TEXT_PART|\\[(?:$TEXT_PART)*+])*+"
    private const val TEXT_BODY = "\\[(?!\\[[^\\]\\n]*]])($LINK_TEXT)]"

    // A Markdown link's target, with a title after it if any: in `<…>` any character but `>` and a line break
    // (`<Plan (v2.md>`), else no `<` first and one level of parentheses (`wiki/Dune_(novel)`), as CommonMark reads it.
    private const val TARGET_PARTS = "(?:[^()\\n]++|\\([^()\\n]*+\\))*+"
    private const val LINK_TARGET = "<[^>\\n]*>$TARGET_PARTS|(?!<)$TARGET_PARTS"
    private const val MARKDOWN_BODY = "$TEXT_BODY\\(($LINK_TARGET)\\)"

    /** What a wiki link's target cannot hold, read as heading, block or label: `#`, `^` and `|`. */
    const val LINK_BREAKER_CHARS = "#^|"
    val LINK_BREAKERS = Regex("[$LINK_BREAKER_CHARS]")

    const val LINK_NAME_BREAKERS = "$LINK_BREAKER_CHARS[]"

    /** A scheme opening a link's target (`https:`, `mailto:`, `obsidian:`), which no note's path has. */
    val SCHEME = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    /** The title after a Markdown link's address: `[text](address "title")`. */
    val LINK_TITLE = Regex("\\s+(?:\"[^\"]*\"|'[^']*')$")

    const val EMBED_MARK = "!"
    const val EMBED_MARK_CHAR = '!'

    const val WIKI_EMBED_OPEN = EMBED_MARK + MarkdownSyntax.WIKI_LINK_OPEN

    /**
     * `[[target]]`, `[[target|label]]`, `![[file|300]]`. Group 1: the embed's `!` (empty for a link); 2: the target; 3:
     * what follows the first `|`, or null.
     */
    val WIKI_LINK = Regex("(!?)$WIKI_BODY")

    /** With the groups of [WIKI_LINK]. */
    val WIKI_EMBED = Regex("(!)$WIKI_BODY")

    /**
     * `[text](target)`, `![alt](path)`. Group 1: the embed's `!`; 2: the text; 3: the target, which may hold one level
     * of parentheses.
     */
    val MARKDOWN_LINK = Regex("(!?)$MARKDOWN_BODY")

    /** `[text](https://…)`: group 1 the text, 2 the address, with no space and one level of parentheses at most. */
    val WEB_LINK = Regex("$TEXT_BODY\\((https?://(?:[^()\\s]++|\\([^()\\s]*+\\))++)\\)")

    /**
     * The pattern [bracketed], a text in its own brackets, with the target that makes it a link if one follows, which
     * the text's end may cut: `[@1](https://…)`.
     */
    fun withTarget(bracketed: String): String =
        "(?:$bracketed)(?:\\((?:[^\\s()]++|\\([^\\s()]*+\\))*+(?:\\)|\\z))?"

    /** The pattern [text] between square brackets, the last of them cut by the text's end or not: `[[@1]]`. */
    fun inBrackets(text: String): String = "\\[[ \\t]*+(?:$text)[ \\t]*+(?:]|\\z)"

    /** With the groups of [MARKDOWN_LINK]. */
    val MARKDOWN_EMBED = Regex("(!)$MARKDOWN_BODY")

    /**
     * An embed's size, its last `|` with it, escaped in a table: `|300`, `|300x200`, `\|300`. Group 1 holds the width.
     */
    val EMBED_SIZE_AT_END = Regex("\\\\?\\|\\s*(\\d{1,5})(?:x\\d{1,5})?\\s*$")

    /** An Obsidian comment, `%%` to `%%`, across lines too. */
    val COMMENT = Regex("(?s)%%.*?%%")

    /** A pattern for one-backtick code whose text opens with [opening]. */
    fun codeOpeningWith(opening: String): String = "`(?:$opening)[^`\\n]*`"

    /** A pattern for [text] written plain or as one-backtick code. */
    fun plainOrCode(text: String): String = "`?(?:$text)`?"

    private const val LINK_PATTERN = "!?(?:$WIKI_BODY|$MARKDOWN_BODY)"

    val LINK = Regex(LINK_PATTERN)

    /** A link or embed, else the first of [others] that matches: a URL or a `#` inside a link is the link's. */
    fun linkOr(others: List<String>, options: Set<RegexOption> = emptySet()): Regex = Regex(
        (listOf(LINK_PATTERN) + others).joinToString("|"),
        options
    )

    /** A line of links and embeds alone, with what [joiner] matches between and after them. */
    fun linksAlone(joiner: String): Regex = Regex("^(?:$LINK_PATTERN(?:$joiner)*+)++\\s*$")

    /** [text] with each link as it reads ([wikiTextIn], [markdownTextIn]). */
    fun withLinksShown(text: String): String = text
        .replace(regex = WIKI_LINK) { wikiTextOf(it) }
        .replace(regex = MARKDOWN_LINK) { shown(it, markdownTextIn(it)) }

    /** What a [WIKI_LINK] match reads as ([wikiTextIn]). */
    fun wikiTextOf(link: MatchResult): String = shown(link, wikiTextIn(link))

    private fun shown(link: MatchResult, text: IntRange): String =
        link.value.substring(text.first - link.range.first, text.last + 1 - link.range.first)

    /** Where a [WIKI_LINK] match holds what it reads as: its label, an embed's caption, or its target without one. */
    fun wikiTextIn(link: MatchResult): IntRange {
        val label = link.groups[LABEL_GROUP]
        val written = label?.value.orEmpty()
        val shown = if (isEmbed(link)) EmbedOption.ofWiki(written).caption.orEmpty() else written
        if (label != null && shown.isNotEmpty()) return startOf(label, shown.length)

        val target = link.groups[TARGET_GROUP] ?: return IntRange.EMPTY
        return startOf(target, withoutTableEscape(target.value).length)
    }

    /** Where a [MARKDOWN_LINK] match holds what it reads as: its text, or an embed's caption, without its size. */
    fun markdownTextIn(link: MatchResult): IntRange {
        val text = link.groups[TEXT_GROUP] ?: return IntRange.EMPTY
        val shown = if (isEmbed(link)) EmbedOption.of(text.value).caption.orEmpty() else text.value
        return startOf(text, shown.length)
    }

    private fun startOf(group: MatchGroup, length: Int): IntRange = group.range.first until group.range.first + length

    private fun isEmbed(link: MatchResult): Boolean = link.groupValues[EMBED_GROUP].isNotEmpty()

    /**
     * The notes [text]'s wiki links name, as written and trimmed, without heading; a link to its own note
     * (`[[#Steps]]`) names none.
     */
    fun notesLinkedIn(text: String): Sequence<String> = WIKI_LINK
        .findAll(input = text)
        .map {
            it
                .groupValues[TARGET_GROUP]
                .substringBefore(MarkdownSyntax.HEADING_ANCHOR_CHAR)
                .trim()
        }.filter { it.isNotEmpty() }

    /** [written]'s target when it is one whole wiki link (`[[Arepas|mine]]`, `![[a.png]]`); any other text as it is. */
    fun targetOf(written: String): String = WIKI_LINK
        .matchEntire(written.trim())
        ?.groupValues
        ?.get(TARGET_GROUP)
        ?: written

    /**
     * A [WIKI_LINK] match's target and label (null for none); in a table `[[A\|b]]` is `A` and `b`, and a label's own
     * `\|` is a pipe.
     */
    fun wikiPartsOf(link: MatchResult): Pair<String, String?> {
        val target = link.groupValues[TARGET_GROUP]
        val label = link.groups[LABEL_GROUP]?.value ?: return target to null

        return withoutTableEscape(target = target) to label.replace(
            MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED,
            MarkdownSyntax.LINK_LABEL_SEPARATOR
        )
    }

    /** A wiki link's [target] without a table's pipe escape: `A\` of `[[A\|b]]` is `A`. */
    fun withoutTableEscape(target: String): String = target.removeSuffix(TABLE_ESCAPE)

    /** The addresses of [text]'s Markdown links and embeds ([destinationOf]). */
    fun destinationsIn(text: String): Sequence<String> = MARKDOWN_LINK
        .findAll(input = text)
        .map { destinationOf(it.groupValues[MARKDOWN_TARGET_GROUP]) }

    /**
     * [line] with everything but prose blanked in place: inline code, wiki links, a Markdown link's target and web
     * addresses.
     */
    fun proseOf(line: String): String {
        val text = line.toCharArray()

        val blank = { range: IntRange ->
            range.forEach { text[it] = ' ' }
        }

        INLINE_CODE.findAll(input = line).forEach { blank(it.range) }
        WIKI_LINK.findAll(input = line).forEach { blank(it.range) }
        WEB_ADDRESS.findAll(input = line).forEach { blank(it.range) }

        MARKDOWN_LINK.findAll(input = line).forEach { link ->
            val textEnd = link.groups[TEXT_GROUP]?.range?.last ?: return@forEach
            blank(textEnd + 1..link.range.last)
        }

        return text.concatToString()
    }

    /** An address as far as it is written, whatever mark ends it. */
    val WEB_ADDRESS = Regex("https?://\\S+")

    /** Without the `<>` around it or a title after it (`a.pdf "Deal"`). */
    fun destinationOf(target: String): String {
        val trimmed = target.trim()
        val isBracketed = trimmed.startsWith(DESTINATION_OPEN)

        return if (isBracketed) {
            trimmed.drop(n = 1).substringBefore(DESTINATION_CLOSE)
        } else {
            trimmed.substringBefore(' ')
        }
    }

    /** What follows the address in a Markdown link's [target]: a title (`"Deal"`), or nothing. */
    fun afterDestinationOf(target: String): String {
        val trimmed = target.trim()

        val end = if (trimmed.startsWith(DESTINATION_OPEN)) {
            DESTINATION_CLOSE
        } else {
            destinationOf(trimmed)
        }

        return trimmed.substringAfter(end).trim()
    }

    fun unbracketed(written: String): String = written.removeSurrounding(DESTINATION_OPEN, DESTINATION_CLOSE)

    fun isBracketed(written: String): Boolean = unbracketed(written = written) != written

    /**
     * The note [target] names, without heading or block; empty for its own note (`#Steps`). With [isBareBlockCut], a
     * block without `#` (`Arepas^dough`) goes too.
     */
    fun noteOfTarget(target: String, isBareBlockCut: Boolean = false): String {
        val note = target.substringBefore(MarkdownSyntax.HEADING_ANCHOR_CHAR)
        if (!isBareBlockCut) return note
        return note.substringBefore(MarkdownSyntax.BLOCK_ANCHOR_CHAR)
    }

    /** After the first `#`: `Steps`, `^dough`, `A#B`; or empty. */
    fun anchorOfTarget(target: String): String = target.substringAfter(
        MarkdownSyntax.HEADING_ANCHOR_CHAR,
        ""
    )

    /** Outermost first: `Plan#Steps` is `Plan`, then `Steps`. */
    fun headingsOfAnchor(anchor: String): List<String> = anchor.split(MarkdownSyntax.HEADING_ANCHOR_CHAR)

    /** The block id [anchor] names (`^dough`), or null. */
    fun blockOfAnchor(anchor: String): String? = anchor
        .takeIf { it.startsWith(MarkdownSyntax.BLOCK_ANCHOR_CHAR) }
        ?.drop(n = 1)

    /** Whether [target] is a place in the link's own note (`#Steps`). */
    fun isOwnNoteTarget(target: String): Boolean = target.startsWith(MarkdownSyntax.HEADING_ANCHOR_CHAR)

    private const val DESTINATION_OPEN = "<"
    private const val DESTINATION_CLOSE = ">"

    /** The groups of [WIKI_LINK] and [WIKI_EMBED]: the embed's `!`, the target, the label. */
    // The backslash before an escaped pipe ([MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED]).
    private val TABLE_ESCAPE = MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED.removeSuffix(
        MarkdownSyntax.LINK_LABEL_SEPARATOR
    )

    const val EMBED_GROUP = 1
    const val TARGET_GROUP = 2
    const val LABEL_GROUP = 3

    /** The groups of [MARKDOWN_LINK] and [MARKDOWN_EMBED] past the `!`: the text, the target. */
    const val TEXT_GROUP = 2
    const val MARKDOWN_TARGET_GROUP = 3

    const val WEB_ADDRESS_GROUP = 2

    /** A run of backticks, its text, the same run again. Group 1 holds the run, 2 the text. */
    val INLINE_CODE = Regex("(`+)(.+?)\\1")

    // What a code span never holds; a single line break it may.
    private val BLANK_LINE = Regex("\\n[ \\t]*\\n")

    /** A code span's text without its backticks, across a line break too; [span] as it is when it is no code span. */
    fun codeOf(span: String): String {
        val isCode = span.any { it !in MarkdownSyntax.INLINE_CODE } && !BLANK_LINE.containsMatchIn(span)
        if (!isCode) return span
        val opening = span.indexOfFirst { it !in MarkdownSyntax.INLINE_CODE }
        val closing = span.lastIndex - span.indexOfLast { it !in MarkdownSyntax.INLINE_CODE }
        val marks = minOf(opening, closing)
        return span.substring(marks, span.length - marks)
    }

    fun opensCode(text: String): Boolean = text.startsWith(MarkdownSyntax.INLINE_CODE)
}
