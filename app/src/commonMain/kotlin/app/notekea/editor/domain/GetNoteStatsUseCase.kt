package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.TextTagFinder
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * Counts a note's [NoteStats]: words are runs holding a letter or digit (Markdown marks are not words), links are those
 * [linkFinder] finds outside code, tags are text `#tags` and `propertyTags` counted once, tasks are checklist items.
 */
class GetNoteStatsUseCase(private val linkFinder: LinkFinder) {
    private val textTagFinder = TextTagFinder()
    private val taskFinder = TaskFinder()

    operator fun invoke(body: String, propertyTags: List<String>): NoteStats {
        val tasks = taskFinder.tasks(body)
        val tags = textTagFinder.tags(lines = body.lineSequence()) + propertyTags

        return NoteStats(
            body.lineSequence().sumOf { line ->
                wordsOf(line = line).count { word ->
                    word.any { it.isLetterOrDigit() }
                }
            },
            linkFinder.find(body).size,
            tags.map { it.lowercase() }.distinct().size,
            tasks.size,
            tasks.count { it.isDone }
        )
    }

    // A line's words without a task's box, whose state (`[x]`) is a mark, not a word ([LineMarks]).
    private fun wordsOf(line: String): List<String> {
        val marks = LineMarks.of(line)

        return line
            .removeRange(startIndex = marks.boxStart, endIndex = marks.textStart)
            .split(StringPatterns.WHITESPACE)
    }
}
