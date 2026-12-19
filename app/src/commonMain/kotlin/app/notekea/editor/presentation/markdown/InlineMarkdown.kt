package app.notekea.editor.presentation.markdown

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck

/**
 * The formats and links of one [line], which starts [offset] characters into the note, in order of precedence: what
 * code or a link target covers is not searched again.
 */
internal class InlineMarkdown(
    private val line: String,
    private val offset: Int
) {
    private val spans = mutableListOf<HighlightSpan>()
    private val elements = mutableListOf<MarkdownElement>()
    private val covered = mutableListOf<IntRange>()

    fun read(from: Int): MarkdownReading {
        // Every pattern needs one of these characters: a line without any (most prose) is not searched.
        val hasMarks = line.any { it in TRIGGERS } || ADDRESS_MARK in line
        if (hasMarks) find(from = from)

        return MarkdownReading(
            spans = spans,
            elements = elements.map { it.movedBy(offset = offset) },
            lineMarks = emptyList()
        )
    }

    private fun find(from: Int) {
        matches(regex = INLINE_CODE, from = from).forEach {
            wrapped(match = it, kind = HighlightKind.CODE_INLINE)
            covered += it.range
        }

        matches(regex = WIKI_LINK, from = from).forEach {
            wikiLink(match = it)
            covered += it.range
        }

        matches(regex = MARKDOWN_LINK, from = from).forEach { markdownLink(match = it) }
        addresses(from = from)
        val boldItalic = matches(regex = BOLD_ITALIC, from = from, isFormat = true)
        boldItalic.forEach { wrapped(it, HighlightKind.BOLD, HighlightKind.ITALIC) }

        FORMATS.forEach { (kind, regex) ->
            matches(regex = regex, from = from, isFormat = true)
                .filter { match ->
                    boldItalic.none { it.range.first == match.range.first }
                }
                .forEach { wrapped(it, kind) }
        }

        matches(regex = MarkdownSyntax.TAG, from = from).forEach { tag(match = it) }
    }

    /** Matches from [from] that do not touch what is covered already; a format can hold it whole, as a bold link. */
    private fun matches(
        regex: Regex,
        from: Int,
        isFormat: Boolean = false
    ): List<MatchResult> = regex
        .findAll(input = line, startIndex = from)
        .filter { match ->
            val content = if (isFormat) match.groups[2]!!.range else IntRange.EMPTY

            covered.none {
                val isTouched = it.first <= match.range.last && match.range.first <= it.last
                val isHeld = it.first >= content.first && it.last <= content.last
                isTouched && !isHeld
            }
        }
        .toList()

    /** Group 1 is the opening syntax, group 2 the content and group 3 the closing syntax. */
    private fun wrapped(match: MatchResult, kind: HighlightKind, inner: HighlightKind? = null) {
        val content = match.groups[2]!!.range
        add(match = match, content = content, kind = kind)
        inner?.let { spans += span(kind = it, range = content) }
    }

    /** A wiki link shows its label, else its target; an embedded file its caption, never the width it asks for. */
    private fun wikiLink(match: MatchResult) {
        val label = match.groups[2]!!.range
        val opening = match.groups[1]!!.value
        val isEmbed = opening.startsWith(char = EMBED_MARK)
        val targetStart = match.range.first + opening.indexOf(char = '[') + 2
        val hasTarget = label.first > targetStart + 1

        val isWidth =
            isEmbed &&
                hasTarget &&
                WIDTH.matches(input = match.groupValues[2])

        // In a table the `|` before the width is escaped, and its `\` is no part of the name either.
        val separator = line.substring(
            startIndex = 0,
            endIndex = label.first - 1
        )
            .removeSuffix(suffix = ESCAPE)

        val content = if (isWidth) targetStart until separator.length else label
        val target = line.substring(startIndex = targetStart).substringBefore(delimiter = ']')
        val isFile = isEmbed && isOtherFile(target = target.substringBefore(delimiter = '|'))
        add(match, content, HighlightKind.WIKI_LINK, isEmbed, isFile)
    }

    /** Whether [target] names a file that is not a picture nor a note: it is read in the text as a link. */
    private fun isOtherFile(target: String): Boolean {
        val name = target.removeSuffix(suffix = ESCAPE).trim()
        val isNote = name.endsWith(suffix = RelativePath.MARKDOWN_EXTENSION, ignoreCase = true)

        return FILE_EXTENSION.containsMatchIn(input = name) &&
            !isNote &&
            AttachmentKind.of(name = name) != AttachmentKind.IMAGE
    }

    /** `[text](target)`: the text is the link; an image without one shows its address. */
    private fun markdownLink(match: MatchResult) {
        val text = match.groups[2]!!.range
        val written = match.groupValues[2]
        val hasNothing = written.isBlank() && match.groupValues[3].isBlank()
        if (hasNothing) return
        val isEmbed = match.groupValues[1].startsWith(char = EMBED_MARK)
        val width = WIDTH_AFTER_TEXT.find(input = written)?.takeIf { isEmbed }
        val shown = written.length - (width?.value?.length ?: 0)

        val content = if (shown == 0) {
            match.groups[3]!!.range
        } else {
            text.first until text.first + shown
        }

        add(match, content, HighlightKind.LINK, isEmbed)
        covered += match.range.first until content.first
        covered += content.last + 1..match.range.last
        if (shown == 0) covered += content
    }

    /** An address alone is a link that shows itself, without the `<` and `>` it may have around it. */
    private fun addresses(from: Int) {
        listOf(BRACKETED_ADDRESS, WebAddress.BARE).forEach { regex ->
            val links = elements.toList()

            matches(regex = regex, from = from)
                .filter { match ->
                    links.none {
                        it.start <= match.range.last && match.range.first < it.end
                    }
                }
                .forEach { match ->
                    add(match, match.groups.last()!!.range, HighlightKind.LINK)
                    covered += match.range
                }
        }
    }

    private fun add(
        match: MatchResult,
        content: IntRange,
        kind: HighlightKind,
        isEmbed: Boolean = false,
        isFile: Boolean = false
    ) {
        val element = MarkdownElement(
            kind = kind,
            start = match.range.first,
            contentStart = content.first,
            contentEnd = content.last + 1,
            end = match.range.last + 1,
            isEmbed = isEmbed,
            isFile = isFile
        )

        elements += element
        spans += span(kind = HighlightKind.SYNTAX, range = element.opening)
        spans += span(kind = kind, range = content)
        spans += span(kind = HighlightKind.SYNTAX, range = element.closing)
    }

    /** The tag that makes a note a deck is for Notekea, not to read: none of it is shown. */
    private fun tag(match: MatchResult) {
        spans += span(kind = HighlightKind.TAG, range = match.range)
        val isDeckTag = match.groupValues[1].equals(other = StudyDeck.TAG, ignoreCase = true)
        if (!isDeckTag) return
        val end = match.range.last + 1
        elements += MarkdownElement(HighlightKind.TAG, match.range.first, end, end, end)
    }

    private fun span(kind: HighlightKind, range: IntRange): HighlightSpan = HighlightSpan(
        kind = kind,
        start = offset + range.first,
        end = offset + range.last + 1
    )

    // A mark after a `\` is text: it opens and closes nothing.
    private companion object {
        const val ADDRESS_MARK = "://"
        val BRACKETED_ADDRESS = Regex(pattern = "<(https?://[^\\s<>]+)>")
        val FILE_EXTENSION = Regex(pattern = "\\.[A-Za-z0-9]{1,8}$")
        val BOLD = Regex(pattern = "(?<!\\\\)(\\*\\*|__)(?=\\S)(.+?)(?<=[^\\s\\\\])(\\1)")
        val BOLD_ITALIC =
            Regex(pattern = "(?<!\\\\)(\\*\\*\\*)(?=[^\\s*])(.+?)(?<=[^\\s*\\\\])(\\*\\*\\*)")
        const val EMBED_MARK = '!'
        const val ESCAPE = "\\"
        val HIGHLIGHT = Regex(pattern = "(?<!\\\\)(==)(?=\\S)(.+?)(?<=[^\\s\\\\])(==)")
        val INLINE_CODE = Regex(pattern = "(`+)(.+?)(\\1)")

        val ITALIC = Regex(
            pattern = "((?<![*\\w\\\\])\\*(?![*\\s])|(?<![_\\w\\\\])_(?![_\\s]))(.+?)((?<=[^\\s\\\\])\\1(?!\\w|\\1))"
        )

        val MARKDOWN_LINK = Regex(pattern = "(!?\\[)([^\\]\\n]*)]\\(([^)\\n]*)\\)")
        val STRIKETHROUGH = Regex(pattern = "(?<!\\\\)(~~)(?=\\S)(.+?)(?<=[^\\s\\\\])(~~)")
        const val TRIGGERS = "`[*_#~="
        val WIDTH = Regex(pattern = "\\s*\\d{1,5}(?:x\\d{1,5})?\\s*")
        val WIDTH_AFTER_TEXT = Regex(pattern = "\\|\\s*\\d{1,5}(?:x\\d{1,5})?\\s*$")
        val WIKI_LINK = Regex(pattern = "(!?\\[\\[(?:[^\\]|\\n]*\\|)?)([^\\]\\n]+)(]])")

        val FORMATS = listOf(
            HighlightKind.BOLD to BOLD,
            HighlightKind.ITALIC to ITALIC,
            HighlightKind.STRIKETHROUGH to STRIKETHROUGH,
            HighlightKind.HIGHLIGHT to HIGHLIGHT
        )
    }
}
