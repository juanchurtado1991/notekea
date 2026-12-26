package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.frame.FrameWords
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes on the topic of a note read: those it links or that share a tag with it, when they write a word of the
 * task, each with its lines that do ([TopicLines]).
 */
internal object TopicNotes {
    suspend fun of(
        note: NoteEntry,
        text: String,
        context: ToolContext,
        cache: NoteTextCache
    ): Map<RelativePath, List<String>> {
        val words = FrameWords.of(context.task.text)
        val isAboutNothing = words.isEmpty() || isBlank(text)
        if (isAboutNothing) return emptyMap()

        val read = context.reads.read.toSet() + note.file.path

        val tags = note.allTags.map { it.lowercase() }.toSet()

        val linked = MarkdownPatterns
            .notesLinkedIn(text = text)
            .mapNotNull { context.noteNamed(it) }
            .toSet()

        val near = context.looked.filter { other ->
            val path = other.file.path
            val isNear = path in linked || other.allTags.any { it.lowercase() in tags }

            path.isMarkdown &&
                path !in read &&
                isNear
        }

        if (near.isEmpty() || near.size > MOST_NEAR) return emptyMap()

        return cache
            .textsOf(vaultPath = context.vaultPath, notes = near)
            .asSequence()
            .map { (path, near) -> path to TopicLines.of(near.body, words) }
            .filter { (_, lines) -> lines.isNotEmpty() }
            .take(MOST)
            .toMap()
    }

    // Headings and empty bullets alone, as a template or the note just made from one: it is about nothing yet, or
    // told to read the other meetings, a model puts their decisions in it.
    // A heading that links a note says something: an index's "## [[Basil]]".
    private fun isBlank(text: String): Boolean = text.lines().all { line ->
        val isLinked = MarkdownPatterns.WIKI_LINK.containsMatchIn(line)
        val isBareHeading = LineMarks.of(line).isHeading && !isLinked
        isBareHeading || line.none { it.isLetterOrDigit() }
    }

    private const val MOST = 3

    // A tag on most of the vault ("#journal" on every day) says nothing of the topic.
    private const val MOST_NEAR = 25
}
