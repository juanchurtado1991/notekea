package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.TextTagFinder
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * Counts what a note's [NoteStats] say from its body: words are runs of text holding a letter or a digit (Markdown's
 * own marks, like `#`, `-`, `>` or a checked task's `[x]`, are not words), links are those [linkFinder] finds outside
 * code, tags are the text's `#tags` and its `propertyTags`, each counted once, and tasks are its checklist items.
 */
class GetNoteStatsUseCase(private val linkFinder: LinkFinder) {
    private val textTagFinder = TextTagFinder()
    private val taskFinder = TaskFinder()

    operator fun invoke(body: String, propertyTags: List<String>): NoteStats {
        val tasks = taskFinder.tasks(text = body)
        val tags = textTagFinder.tags(lines = body.lineSequence()) + propertyTags

        return NoteStats(
            words = body.lineSequence().sumOf { line ->
                wordsOf(line = line).count { word ->
                    word.any { it.isLetterOrDigit() }
                }
            },
            links = linkFinder.find(markdown = body).size,
            tags = tags.map { it.lowercase() }.distinct().size,
            tasks = tasks.size,
            doneTasks = tasks.count { it.isDone }
        )
    }

    // A line's words without a task's box, whose state (`[x]`) is a mark, not a word ([LineMarks]).
    private fun wordsOf(line: String): List<String> {
        val marks = LineMarks.of(line = line)

        return line
            .removeRange(startIndex = marks.boxStart, endIndex = marks.textStart)
            .split(StringPatterns.WHITESPACE)
    }
}
