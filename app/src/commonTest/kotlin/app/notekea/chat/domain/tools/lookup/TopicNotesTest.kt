package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeWordForms
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A template of headings and empty bullets points the turn to no other note. */
class TopicNotesTest {
    private val store = FakeNoteContentStore()

    // Whether a note tagged as the design review is, holding [text], says to read the review too.
    private suspend fun isRelated(text: String): Boolean {
        store.texts[RelativePath(READ)] = text
        store.texts[RelativePath(REVIEW)] = "Marta: the sidebar keeps bookmarks above the folders."

        val context = ToolContext(
            VAULT,
            listOf(READ, REVIEW).map { entry(it, metadata = tags("meeting")) },
            TurnTask("new meeting note for a call with Marta about the sidebar"),
            null
        )

        ReadTool(NoteTextCache(store), FakeWordForms()).run(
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

    // "Read Work/Budget too, it is about the same topic", of a task about the home budget.
    @Test
    fun `a namesake of the note meant is never said to be of its topic`() = runTest {
        val home = RelativePath("Home/Budget.md")
        val work = RelativePath("Work/Budget.md")
        store.texts[home] = "The budget of the house is 9,600."
        store.texts[work] = "The budget of the office is 68,000."

        val related = listOf(false, true).map { isGuessed ->
            val context = ToolContext(
                VAULT,
                listOf(home, work).map { entry(it.value, metadata = tags("money")) },
                TurnTask("what is in my home budget?"),
                null,
                frame = TaskFrame(
                    listOf(FrameTarget(home, isGuessed = isGuessed)),
                    FrameCount.ONE,
                    listOf(home, work)
                )
            )

            ReadTool(NoteTextCache(store), FakeWordForms())
                .run(ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to home.bare())), context)
            context.reads.related
        }

        assertEquals(
            listOf(emptyList(), listOf(work)),
            related
        )
    }

    private companion object {
        const val READ = "Meetings/Call.md"
        const val REVIEW = "Meetings/Design review.md"
    }
}
