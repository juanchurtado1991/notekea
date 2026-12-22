package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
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

    // Whether a note tagged as the design review is, holding [text], says to read the review too.
    private suspend fun isRelated(text: String): Boolean {
        store.texts[RelativePath(READ)] = text
        store.texts[RelativePath(REVIEW)] = "Marta: the sidebar keeps bookmarks above the folders."

        val context = ToolContext(
            VAULT,
            listOf(READ, REVIEW).map { entry(it, metadata = tags("meeting")) },
            "new meeting note for a call with Marta about the sidebar",
            null
        )

        ReadTool(noteTextCache = NoteTextCache(store)).run(
            ToolCall(
                "read",
                mapOf(ReadTool.NOTE to READ)
            ),
            context
        )

        return context.reads.related.isNotEmpty()
    }

    @Test
    fun `a note of headings and empty bullets alone points to no other note, one with a line of text does`() = runTest {
        val found = listOf(
            "# {{title}}\n\n## Agenda\n\n- \n\n## Decisions\n\n- [ ]",
            "# Call\n\n## Agenda\n\n- The sidebar",
            "# Calls\n\n## [[Design review]]"
        ).map { isRelated(it) }

        assertEquals(
            listOf(false, true, true),
            found
        )
    }

    private companion object {
        const val READ = "Meetings/Call.md"
        const val REVIEW = "Meetings/Design review.md"
    }
}
