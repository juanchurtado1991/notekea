package app.notekea.core.notes.domain.text

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax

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

    fun tagsIn(line: String): Sequence<MatchResult> = if (MarkdownSyntax.mayHoldTag(line)) {
        MarkdownSyntax.TAG.findAll(MarkdownPatterns.proseOf(line))
    } else {
        emptySequence()
    }
}
