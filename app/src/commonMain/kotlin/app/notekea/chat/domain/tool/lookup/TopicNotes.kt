package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameWords
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath

/**
 * The notes on the topic of a note read (`docs/agent-figures.md`): those it links or that share a tag with it, when
 * they write a word of the task, as papá's allergy sat in a second note of the same tag. No word list decides it.
 */
internal object TopicNotes {
    suspend fun of(
        note: NoteEntry,
        text: String,
        context: ToolContext,
        cache: NoteTextCache
    ): List<RelativePath> {
        // A task about every note a condition picks out asks of those notes, found by their folder or tag and marked
        // one by one (`ConditionMembers`); a note on the topic of one is none of them. Told to read it, the 12B summed
        // up the reading challenge and the budget among "all my book notes" (suite3 26, 2026-12-18).
        val isOfCondition = context.frame?.count == FrameCount.EVERY

        val words = FrameWords.of(text = context.task)
        val isAboutNothing = words.isEmpty() || isBlank(text = text)
        if (isOfCondition || isAboutNothing) return emptyList()

        val read = context.reads.read.toSet() + note.file.path

        val tags = note.allTags.map { it.lowercase() }.toSet()

        val linked = LINK
            .findAll(input = text)
            .mapNotNull { context.noteNamed(name = it.groupValues[1].trim()) }
            .toSet()

        val near = context.looked.filter { other ->
            val path = other.file.path
            val isNear = path in linked || other.allTags.any { it.lowercase() in tags }

            path.isMarkdown &&
                path !in read &&
                isNear
        }

        if (near.isEmpty() || near.size > MOST_NEAR) return emptyList()

        return cache
            .textsOf(vaultPath = context.vaultPath, notes = near)
            .filter { (_, near) ->
                val written = FrameWords.of(text = near.body)

                words.any { word ->
                    written.any { FrameWords.isAlike(word, it) }
                }
            }
            .keys
            .take(n = MOST)
    }

    // Headings and empty bullets alone, as a template or the note just made from one: it is about nothing yet. Told to
    // read the other meetings, the 12B put their decisions in it (held-out 20 and suite 2, 2026-12-16).
    // A heading that links a note says something: an index's "## [[Basil]]".
    private fun isBlank(text: String): Boolean = text.lines().all { line ->
        val isBareHeading =
            HEADING.containsMatchIn(input = line) && !LINK.containsMatchIn(input = line)

        isBareHeading || line.none { it.isLetterOrDigit() }
    }

    private val HEADING = Regex(pattern = "^\\s*#{1,6}\\s")
    private val LINK = Regex(pattern = "\\[\\[([^\\]|#^]+)")
    private const val MOST = 3

    // A tag on most of the vault ("#journal" on every day) says nothing of the topic.
    private const val MOST_NEAR = 25
}
