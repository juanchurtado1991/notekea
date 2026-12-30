package app.notekea.feature.editor.domain.note

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.text.TextTagFinder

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

    private fun wordsOf(line: String): List<String> {
        val marks = LineMarks.of(line)

        return line
            .removeRange(startIndex = marks.boxStart, endIndex = marks.textStart)
            .split(StringPatterns.WHITESPACE)
    }
}
