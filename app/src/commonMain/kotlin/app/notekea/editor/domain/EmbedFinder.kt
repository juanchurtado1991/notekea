package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.forEachLineOutsideCode
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.notes.domain.links.percentDecoded

/**
 * The embedded files of a note's text, as Obsidian reads them: `![[file|300]]` (a width or a caption), `![alt](path)`
 * (in `<…>` or percent-encoded, `|300` after the alt) and `![Title](https://youtu.be/…)`. Notes embedded are found
 * only when asked for, marked [Embed.isNote]; anything in code is left out.
 */
class EmbedFinder {
    fun embeds(text: String, includeNotes: Boolean = false): List<Embed> {
        val embeds = mutableListOf<Embed>()

        text.forEachLineOutsideCode { start, end ->
            embeds += embedsOf(
                text.substring(start, end),
                start
            )
        }

        return embeds.filter {
            val isShown = EmbedTarget.isFile(it.target) || isYouTube(it.target)
            if (it.isNote) includeNotes else isShown
        }
    }

    private fun embedsOf(line: String, offset: Int): List<Embed> {
        val code = MarkdownPatterns.INLINE_CODE
            .findAll(input = line)
            .map { it.range }
            .toList()

        val wiki = MarkdownPatterns.WIKI_EMBED.findAll(line)

        val markdown = MarkdownPatterns.MARKDOWN_EMBED.findAll(input = line).filter {
            it.groupValues[3].isNotBlank()
        }

        val found = wiki.map { wikiEmbed(it, line, offset) } +
            markdown.map { markdownEmbed(it, line, offset) }

        return found
            .filter { embed ->
                code.none {
                    it.first <= embed.range.first - offset && embed.range.last - offset <= it.last
                }
            }.sortedBy { it.range.first }
            .toList()
    }

    private fun wikiEmbed(match: MatchResult, line: String, offset: Int): Embed {
        val option = match.groups[3]?.value

        val target = MarkdownPatterns.withoutTableEscape(match.groupValues[2]).trim()

        return Embed(
            match.range.first + offset..match.range.last + offset,
            // In a table the `|` before a width is escaped (`![[photo.png\|80]]`), so the target ends with the `\`.
            target,
            EmbedKind.WIKI,
            line.trim() == match.value,
            option?.takeIf {
                WIDTH.matchEntire(input = it) == null
            },
            option?.let {
                WIDTH
                    .matchEntire(it)
                    ?.groupValues
                    ?.get(index = 1)
                    ?.toInt()
            },
            !EmbedTarget.isFile(target)
        )
    }

    private fun markdownEmbed(match: MatchResult, line: String, offset: Int): Embed {
        val alt = match.groupValues[2]
        val width = WIDTH_AFTER_ALT.find(alt)
        val written = match.groupValues[3].trim()

        val isInAngles = MarkdownPatterns.isBracketed(written)

        val target = if (isInAngles) {
            MarkdownPatterns.unbracketed(written)
        } else {
            percentDecoded(written)
        }

        val label = (
            if (width != null) {
                alt.removeRange(width.range)
            } else {
                alt
            }
        ).ifBlank { null }

        return Embed(
            match.range.first + offset..match.range.last + offset,
            target,
            EmbedKind.MARKDOWN,
            line.trim() == match.value,
            label,
            width?.groupValues?.get(1)?.toInt()
        )
    }

    // A YouTube video, shown as its card (`![Title](https://youtu.be/…)`, as Obsidian embeds it).
    private fun isYouTube(target: String): Boolean = YouTubeLinks.idOf(url = target) != null

    companion object {
        private val WIDTH = MarkdownPatterns.EMBED_SIZE
        private val WIDTH_AFTER_ALT = MarkdownPatterns.EMBED_SIZE_AFTER_TEXT
    }
}
