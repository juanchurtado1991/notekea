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
 * task, each with what is given of it ([TopicLines]). One given this turn is not given again.
 */
internal object TopicNotes {
    suspend fun of(
        note: NoteEntry,
        text: String,
        context: ToolContext,
        cache: NoteTextCache
    ): Map<RelativePath, String> {
        val words = FrameWords.of(context.task.text)
        val isAboutNothing = words.isEmpty() || isBlank(text)
        if (isAboutNothing) return emptyMap()

        val near = nearOf(note, text, context)
        if (near.isEmpty() || near.size > MOST_NEAR) return emptyMap()

        val bodies = cache
            .textsOf(vaultPath = context.vaultPath, notes = near)
            .mapValues { (_, read) -> read.body }

        return TopicLines
            .of(bodies, words)
            .entries
            .take(MOST)
            .associate { it.toPair() }
    }

    // The notes [note] links in its [text] or shares a tag with, but for those the turn has read or was given.
    private fun nearOf(note: NoteEntry, text: String, context: ToolContext): List<NoteEntry> {
        val known = context.reads.read.toSet() + context.reads.related + note.file.path
        val tags = note.allTags.map { it.lowercase() }.toSet()

        val linked = MarkdownPatterns
            .notesLinkedIn(text = text)
            .mapNotNull { context.noteNamed(it) }
            .toSet()

        return context.looked.filter { other ->
            val path = other.file.path
            val isNear = path in linked || other.allTags.any { it.lowercase() in tags }

            path.isMarkdown &&
                path !in known &&
                isNear
        }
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
