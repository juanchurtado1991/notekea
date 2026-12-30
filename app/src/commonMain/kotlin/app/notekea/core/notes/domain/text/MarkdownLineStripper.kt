package app.notekea.core.notes.domain.text

import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns

class MarkdownLineStripper {
    fun strip(line: String, ranges: List<IntRange>): PlainLine {
        val removed = BooleanArray(line.length)
        val code = BooleanArray(line.length)

        removeLeadingMarker(line, removed)

        MarkdownPatterns.INLINE_CODE.findAll(input = line).forEach { match ->
            val ticks = match.groupValues[1].length

            match.range.forEach { code[it] = true }

            remove(removed, match.range.first until match.range.first + ticks)

            remove(removed, match.range.last - ticks + 1..match.range.last)
        }

        removeLinkSyntax(line, removed, code)

        COMMENT
            .findAll(input = line)
            .filter {
                !code[it.range.first]
            }.forEach { remove(removed, it.range) }

        listOf(InlineMarks.PAIRED_PLAIN, InlineMarks.ITALIC_PLAIN).forEach { pattern ->
            pattern
                .findAll(input = line)
                .filter {
                    !code[it.range.first]
                }.forEach { match ->
                    val marks = match.groupValues[1].length

                    remove(removed, match.range.first until match.range.first + marks)

                    remove(removed, match.range.last - marks + 1..match.range.last)
                }
        }

        return plainLine(line, removed, ranges)
    }

    private fun removeLeadingMarker(line: String, removed: BooleanArray) {
        remove(removed, 0 until LineMarks.of(line).textStart)
    }

    private fun removeLinkSyntax(line: String, removed: BooleanArray, code: BooleanArray) {
        MarkdownPatterns.WIKI_LINK
            .findAll(input = line)
            .filter {
                !code[it.range.first]
            }.forEach { match ->
                keepOnly(MarkdownPatterns.wikiTextIn(match), match, removed)
            }

        MarkdownPatterns.MARKDOWN_LINK
            .findAll(input = line)
            .filter {
                !code[it.range.first]
            }.forEach { match ->
                keepOnly(MarkdownPatterns.markdownTextIn(match), match, removed)
            }
    }

    private fun keepOnly(text: IntRange, link: MatchResult, removed: BooleanArray) {
        remove(removed, link.range.first until text.first)
        remove(removed, text.last + 1..link.range.last)
    }

    private fun remove(removed: BooleanArray, range: IntRange) {
        range.forEach {
            if (it in removed.indices) removed[it] = true
        }
    }

    private fun plainLine(line: String, removed: BooleanArray, ranges: List<IntRange>): PlainLine {
        val newIndex = IntArray(line.length)

        val text = buildString {
            line.forEachIndexed { index, char ->
                newIndex[index] = length
                if (!removed[index]) append(char)
            }
        }

        val moved = ranges.mapNotNull { range ->
            val kept = range.filter {
                it in line.indices && !removed[it]
            }

            if (kept.isEmpty()) null else newIndex[kept.first()]..newIndex[kept.last()]
        }

        return PlainLine(text.trimEnd(), moved)
    }

    companion object {
        private val COMMENT = Regex("\\s*<!--.*?(?:-->|$)")
    }
}
