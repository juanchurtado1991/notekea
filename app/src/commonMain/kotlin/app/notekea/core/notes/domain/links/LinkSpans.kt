package app.notekea.core.notes.domain.links

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.RelativePath

/*
 * Where a whole link sits in a note's text, around the target a [NoteLink] covers, and how a wiki link is written again
 * as a Markdown link when the note it names can no longer be named by one.
 */

private const val ANGLE_CLOSE = '>'
private const val BAR = "|"
private const val BLOCK = '^'
private const val EMBED = MarkdownPatterns.EMBED_MARK_CHAR
private const val ESCAPE = '\\'
private const val HEADING = "#"
private const val MARKDOWN_CLOSE = ')'
private const val MARKDOWN_MIDDLE = "]("
private const val MARKDOWN_OPEN = '['
private const val WIKI_CLOSE = "]]"
private const val WIKI_OPEN = "[["

/** From its first bracket (or an embed's `!`) to its last. */
fun linkSpan(body: String, link: NoteLink): IntRange = when (link.kind) {
    LinkKind.WIKI -> {
        val open = body.lastIndexOf(WIKI_OPEN, link.targetStart)

        val start = if (open > 0 && body[open - 1] == EMBED) open - 1 else open

        start..(
            body.indexOf(string = WIKI_CLOSE, startIndex = link.targetEnd) + 1
        )
    }

    LinkKind.MARKDOWN_ANGLE, LinkKind.MARKDOWN_ENCODED -> {
        val middle = body.lastIndexOf(MARKDOWN_MIDDLE, link.targetStart)
        val start = openingBracket(body, middle)
        start..body.indexOf(MARKDOWN_CLOSE, link.targetEnd)
    }
}

/**
 * The wiki [link] as a Markdown link from [source] to [target], keeping embed, heading or block and alias: `![[C#
 * notes#Steps|the notes]]` becomes `![the notes](C%23%20notes.md#Steps)`.
 */
fun wikiAsMarkdown(
    body: String,
    link: NoteLink,
    target: RelativePath,
    source: RelativePath
): String {
    val span = linkSpan(body, link)

    // What follows the target inside the brackets: `#heading` or `^block`, then `|alias` (`\|` in a table).
    val rest = body.substring(
        link.targetEnd,
        span.last - 1
    )

    val alias = rest.substringAfter(BAR, "")

    val anchor = rest
        .substringBefore(delimiter = BAR)
        .removeSuffix(suffix = ESCAPE.toString())
        .removePrefix(HEADING)

    val fragment = when {
        anchor.isEmpty() -> ""
        anchor.first() == BLOCK -> HEADING + anchor
        else -> HEADING + spacesEncoded(anchor)
    }

    val markdown = markdownLink(
        alias.ifBlank { target.nameWithoutExtension },
        target,
        source,
        fragment
    )

    return if (body[span.first] == EMBED) EMBED + markdown else markdown
}

/** None of [target]'s characters ends an angle-bracket target. */
fun isAngleLinkable(target: String): Boolean = !target.contains(HEADING) &&
    !target.contains(ANGLE_CLOSE)

/** With its brackets and heading: `<Note.md#Steps>`. */
fun angleSpan(body: String, link: NoteLink): IntRange =
    (link.targetStart - 1)..body.indexOf(ANGLE_CLOSE, link.targetEnd)

/**
 * What replaces [angleSpan] when [written] cannot stand in angle brackets: target and heading encoded, without
 * brackets.
 */
fun angleAsEncoded(body: String, link: NoteLink, written: String): String {
    val span = angleSpan(body, link)

    val anchor = body
        .substring(startIndex = link.targetEnd, endIndex = span.last)
        .removePrefix(HEADING)

    val fragment = if (anchor.isEmpty()) "" else HEADING + spacesEncoded(anchor)

    return spacesEncoded(target = written) + fragment
}

/** Skips brackets escaped inside the text. */
private fun openingBracket(body: String, before: Int): Int {
    var index = before + 1

    do {
        index = body.lastIndexOf(
            MARKDOWN_OPEN,
            index - 1
        )
    } while (isEscaped(body, index))

    return index
}

private fun isEscaped(body: String, index: Int): Boolean = index > 0 && body[index - 1] == ESCAPE
