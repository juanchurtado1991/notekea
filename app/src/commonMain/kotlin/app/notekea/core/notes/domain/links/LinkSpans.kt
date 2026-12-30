package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownPatterns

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

fun wikiAsMarkdown(
    body: String,
    link: NoteLink,
    target: RelativePath,
    source: RelativePath
): String {
    val span = linkSpan(body, link)

    val rest = body.substring(link.targetEnd, span.last - 1)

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

fun isAngleLinkable(target: String): Boolean = !target.contains(HEADING) &&
    !target.contains(ANGLE_CLOSE)

fun angleSpan(body: String, link: NoteLink): IntRange =
    (link.targetStart - 1)..body.indexOf(ANGLE_CLOSE, link.targetEnd)

fun angleAsEncoded(body: String, link: NoteLink, written: String): String {
    val span = angleSpan(body, link)

    val anchor = body
        .substring(startIndex = link.targetEnd, endIndex = span.last)
        .removePrefix(HEADING)

    val fragment = if (anchor.isEmpty()) "" else HEADING + spacesEncoded(anchor)

    return spacesEncoded(target = written) + fragment
}

private fun openingBracket(body: String, before: Int): Int {
    var index = before + 1

    do {
        index = body.lastIndexOf(MARKDOWN_OPEN, index - 1)
    } while (isEscaped(body, index))

    return index
}

private fun isEscaped(body: String, index: Int): Boolean = index > 0 && body[index - 1] == ESCAPE
