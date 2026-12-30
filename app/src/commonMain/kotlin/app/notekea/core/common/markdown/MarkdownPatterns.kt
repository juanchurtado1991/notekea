package app.notekea.core.common.markdown

object MarkdownPatterns {
    private const val WIKI_BODY = "\\[\\[([^\\]|\\n]+)(?:\\|([^\\]\\n]*))?]]"

    // Possessive quantifiers avoid stack overflow on very long link texts; brackets must pair, and `[[x]](y)` is a wiki
    // link.
    private const val TEXT_PART = "\\\\.|[^\\[\\]\\\\\\n]++"
    private const val LINK_TEXT = "(?:$TEXT_PART|\\[(?:$TEXT_PART)*+])*+"
    private const val TEXT_BODY = "\\[(?!\\[[^\\]\\n]*]])($LINK_TEXT)]"

    // Target in `<…>` may hold anything but `>`, else one level of parentheses, as CommonMark reads it.
    private const val TARGET_PARTS = "(?:[^()\\n]++|\\([^()\\n]*+\\))*+"
    private const val LINK_TARGET = "<[^>\\n]*>$TARGET_PARTS|(?!<)$TARGET_PARTS"
    private const val MARKDOWN_BODY = "$TEXT_BODY\\(($LINK_TARGET)\\)"

    const val LINK_NAME_BREAKERS = "#^|[]"

    val SCHEME = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

    val LINK_TITLE = Regex("\\s+(?:\"[^\"]*\"|'[^']*')$")

    const val EMBED_MARK = "!"
    const val EMBED_MARK_CHAR = '!'

    const val WIKI_EMBED_OPEN = EMBED_MARK + MarkdownSyntax.WIKI_LINK_OPEN

    /** Groups: 1 the embed's `!`, 2 the target, 3 what follows the first `|`, or null. */
    val WIKI_LINK = Regex("(!?)$WIKI_BODY")

    val WIKI_EMBED = Regex("(!)$WIKI_BODY")

    /** Groups: 1 the embed's `!`, 2 the text, 3 the target, with one level of parentheses. */
    val MARKDOWN_LINK = Regex("(!?)$MARKDOWN_BODY")

    val WEB_LINK = Regex("$TEXT_BODY\\((https?://(?:[^()\\s]++|\\([^()\\s]*+\\))++)\\)")

    val MARKDOWN_EMBED = Regex("(!)$MARKDOWN_BODY")

    /** Matches an embed's size (`|300`, `|300x200`, `\|300` in a table); group 1 is the width. */
    val EMBED_SIZE_AT_END = Regex("\\\\?\\|\\s*(\\d{1,5})(?:x\\d{1,5})?\\s*$")

    val COMMENT = Regex("(?s)%%.*?%%")

    fun codeOpeningWith(opening: String): String = "`(?:$opening)[^`\\n]*`"

    fun plainOrCode(text: String): String = "`?(?:$text)`?"

    private const val LINK_PATTERN = "!?(?:$WIKI_BODY|$MARKDOWN_BODY)"

    val LINK = Regex(LINK_PATTERN)

    /** Links come first so a URL or `#` inside a link stays part of the link. */
    fun linkOr(others: List<String>, options: Set<RegexOption> = emptySet()): Regex = Regex(
        (listOf(LINK_PATTERN) + others).joinToString("|"),
        options
    )

    fun linksAlone(joiner: String): Regex = Regex("^(?:$LINK_PATTERN(?:$joiner)*+)++\\s*$")

    fun withLinksShown(text: String): String = text
        .replace(regex = WIKI_LINK) { wikiTextOf(it) }
        .replace(regex = MARKDOWN_LINK) { shown(it, markdownTextIn(it)) }

    fun wikiTextOf(link: MatchResult): String = shown(link, wikiTextIn(link))

    private fun shown(link: MatchResult, text: IntRange): String =
        link.value.substring(text.first - link.range.first, text.last + 1 - link.range.first)

    fun wikiTextIn(link: MatchResult): IntRange {
        val label = link.groups[LABEL_GROUP]
        val written = label?.value.orEmpty()
        val shown = if (isEmbed(link)) EmbedOption.ofWiki(written).caption.orEmpty() else written
        if (label != null && shown.isNotEmpty()) return startOf(label, shown.length)

        val target = link.groups[TARGET_GROUP] ?: return IntRange.EMPTY
        return startOf(target, withoutTableEscape(target.value).length)
    }

    fun markdownTextIn(link: MatchResult): IntRange {
        val text = link.groups[TEXT_GROUP] ?: return IntRange.EMPTY
        val shown = if (isEmbed(link)) EmbedOption.of(text.value).caption.orEmpty() else text.value
        return startOf(text, shown.length)
    }

    private fun startOf(group: MatchGroup, length: Int): IntRange = group.range.first until group.range.first + length

    fun isEmbed(link: MatchResult): Boolean = link.groupValues[EMBED_GROUP].isNotEmpty()

    fun notesLinkedIn(text: String): Sequence<String> = WIKI_LINK
        .findAll(input = text)
        .map {
            it
                .groupValues[TARGET_GROUP]
                .substringBefore(MarkdownSyntax.HEADING_ANCHOR_CHAR)
                .trim()
        }.filter { it.isNotEmpty() }

    fun targetOf(written: String): String = WIKI_LINK
        .matchEntire(written.trim())
        ?.groupValues
        ?.get(TARGET_GROUP)
        ?: written

    /** In a table `[[A\|b]]` is target `A`, label `b`; a label's own `\|` is a pipe. */
    fun wikiPartsOf(link: MatchResult): Pair<String, String?> {
        val target = link.groupValues[TARGET_GROUP]
        val label = link.groups[LABEL_GROUP]?.value ?: return target to null

        return withoutTableEscape(target = target) to label.replace(
            MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED,
            MarkdownSyntax.LINK_LABEL_SEPARATOR
        )
    }

    fun withoutTableEscape(target: String): String = target.removeSuffix(TABLE_ESCAPE)

    fun destinationsIn(text: String): Sequence<Pair<String, Boolean>> = MARKDOWN_LINK
        .findAll(input = text)
        .map { destinationOf(it.groupValues[MARKDOWN_TARGET_GROUP]) to isEmbed(it) }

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

    val WEB_ADDRESS = Regex("https?://\\S+")

    fun destinationOf(target: String): String {
        val trimmed = target.trim()
        val isBracketed = trimmed.startsWith(DESTINATION_OPEN)

        return if (isBracketed) {
            trimmed.drop(n = 1).substringBefore(DESTINATION_CLOSE)
        } else {
            trimmed.substringBefore(' ')
        }
    }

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

    fun noteOfTarget(target: String, isBareBlockCut: Boolean = false): String {
        val note = target.substringBefore(MarkdownSyntax.HEADING_ANCHOR_CHAR)
        if (!isBareBlockCut) return note
        return note.substringBefore(MarkdownSyntax.BLOCK_ANCHOR_CHAR)
    }

    fun anchorOfTarget(target: String): String = target.substringAfter(MarkdownSyntax.HEADING_ANCHOR_CHAR, "")

    fun headingsOfAnchor(anchor: String): List<String> = anchor.split(MarkdownSyntax.HEADING_ANCHOR_CHAR)

    fun blockOfAnchor(anchor: String): String? = anchor
        .takeIf { it.startsWith(MarkdownSyntax.BLOCK_ANCHOR_CHAR) }
        ?.drop(n = 1)

    fun isOwnNoteTarget(target: String): Boolean = target.startsWith(MarkdownSyntax.HEADING_ANCHOR_CHAR)

    private const val DESTINATION_OPEN = "<"
    private const val DESTINATION_CLOSE = ">"

    private val TABLE_ESCAPE = MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED.removeSuffix(
        MarkdownSyntax.LINK_LABEL_SEPARATOR
    )

    const val EMBED_GROUP = 1
    const val TARGET_GROUP = 2
    const val LABEL_GROUP = 3

    const val TEXT_GROUP = 2
    const val MARKDOWN_TARGET_GROUP = 3

    const val WEB_ADDRESS_GROUP = 2

    /** Group 1 holds the backtick run, group 2 the text. */
    val INLINE_CODE = Regex("(`+)(.+?)\\1")

    private val BLANK_LINE = Regex("\\n[ \\t]*\\n")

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
