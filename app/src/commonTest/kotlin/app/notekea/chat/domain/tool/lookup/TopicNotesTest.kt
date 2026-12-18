package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite 2 and held-out 20 (2026-12-16): the Meeting template, read, told the 12B to read the other meetings too, and
 * the new note for Marta took their decisions and tasks.
 */
class TopicNotesTest {
    private val store = FakeNoteContentStore()

    // Whether a note tagged as the design review is, holding [text], says to read the review too, in a task [framed].
    private suspend fun isRelated(text: String, framed: TaskFrame? = null): Boolean {
        store.texts[RelativePath(value = READ)] = text
        store.texts[RelativePath(value = REVIEW)] = "Marta: the sidebar keeps bookmarks above the folders."

        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(READ, REVIEW).map { entry(path = it, metadata = tags("meeting")) },
            task = "new meeting note for a call with Marta about the sidebar",
            openNote = null,
            frame = framed
        )

        ReadTool(noteTextCache = NoteTextCache(contentStore = store)).run(
            call = ToolCall(
                name = "read",
                arguments = mapOf(ReadTool.NOTE to READ)
            ),
            context = context
        )

        return context.reads.related.isNotEmpty()
    }

    @Test
    fun `a note of headings and empty bullets alone points to no other note, one with a line of text does`() =
        runTest {
            val found = listOf(
                "# {{title}}\n\n## Agenda\n\n- \n\n## Decisions\n\n- [ ]",
                "# Call\n\n## Agenda\n\n- The sidebar",
                "# Calls\n\n## [[Design review]]"
            ).map { isRelated(text = it) }

            assertEquals(
                expected = listOf(false, true, true),
                actual = found
            )
        }

    // Suite3 26 (2026-12-18): "all my book notes" read the reading list, which pointed to the reading challenge, then
    // the budget; the 12B summed both up among the books.
    @Test
    fun `a note read for a task about every note of a condition points to no other`() = runTest {
        val every = TaskFrame(
            targets = emptyList(),
            count = FrameCount.EVERY,
            candidates = emptyList()
        )

        val found = listOf(null, every).map { frame ->
            isRelated(text = "# Call\n\n## Agenda\n\n- The sidebar", framed = frame)
        }

        assertEquals(
            expected = listOf(true, false),
            actual = found
        )
    }

    private companion object {
        const val READ = "Meetings/Call.md"
        const val REVIEW = "Meetings/Design review.md"
    }
}
