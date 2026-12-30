package app.notekea.feature.chat.domain.tools.lookup

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.frame.FrameWords
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.writing.NoteProperties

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

        val bodies = cache.textsOf(vaultPath = context.vaultPath, notes = near)

        val texts = near
            .filter { it.file.path in bodies }
            .associate { it.file.path to propertiesOf(it) + bodies.getValue(it.file.path).body }

        return TopicLines
            .of(texts, words)
            .entries
            .take(MOST)
            .associate { it.toPair() }
    }

    private fun propertiesOf(note: NoteEntry): String = note
        .metadata
        .properties
        .filterNot { PropertyKeys.isTags(it.key) }
        .joinToString("") { "${NoteProperties.lineOf(it)}\n" }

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

    private fun isBlank(text: String): Boolean = text.lines().all { line ->
        val isLinked = MarkdownPatterns.WIKI_LINK.containsMatchIn(line)
        val isBareHeading = LineMarks.of(line).isHeading && !isLinked
        isBareHeading || line.none { it.isLetterOrDigit() }
    }

    private const val MOST = 3

    private const val MOST_NEAR = 25
}
