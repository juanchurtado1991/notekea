package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * The `#tags` of a note's text as Obsidian reads them, each once in first order. Code, wiki links, link targets and
 * addresses are not text, so `[[#Heading]]` and `https://a.b/#top` are not tags.
 */
class TextTagFinder {
    fun tags(lines: Sequence<String>): List<String> {
        val tags = LinkedHashSet<String>()
        val fences = FenceTracker()

        lines.forEach { line ->
            if (!fences.read(line)) {
                tagsIn(line = line).forEach { tags += it.groupValues[1] }
            }
        }

        return tags.toList()
    }

    /** The `#tags` of a [line] outside fenced code, each match in place, its name in group 1. */
    fun tagsIn(line: String): Sequence<MatchResult> = if (MarkdownSyntax.mayHoldTag(line)) {
        MarkdownSyntax.TAG.findAll(MarkdownPatterns.proseOf(line))
    } else {
        emptySequence()
    }
}
