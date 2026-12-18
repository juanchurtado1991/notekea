package app.notekea.chat.domain.tool

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.tool.app.CountTool
import app.notekea.chat.domain.tool.reading.ListTool
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 25 (2026-12-18): "resúmeme todas las notas de reuniones" listed the meetings by their tag, the Meeting
 * template with them, and the 12B summed the template up as a seventh meeting.
 */
class TaggedNotesTest {
    private val context = ToolContext(
        vaultPath = VAULT,
        notes = listOf(
            entry(path = "Meetings/Kickoff.md", metadata = tags("meeting")),
            entry(
                path = "Meetings/Vendor call.md",
                metadata = tags("meeting", "home")
            ),
            entry(path = "Templates/Meeting.md", metadata = tags("meeting"))
        ),
        task = "resúmeme todas las notas de reuniones",
        openNote = null
    )

    private suspend fun said(tool: ChatTool, vararg arguments: Pair<String, String>): String = tool
        .run(
            call = ToolCall(
                name = tool.name,
                arguments = arguments.toMap()
            ),
            context = context
        )
        .forModel

    @Test
    fun `a tag's notes leave out the template that carries it, its folder lists it`() = runTest {
        val list = ListTool(actionRunner = FakeActionRunner())
        val count = CountTool(noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()))

        assertEquals(
            expected = listOf(
                "list, 2 notes tagged meeting:\nMeetings/Kickoff (#meeting)\n" +
                    "Meetings/Vendor call (#meeting #home)",
                "count: 2 notes in #meeting.",
                "list, 1 notes in \"Templates\":\nTemplates/Meeting (#meeting)"
            ),
            actual = listOf(
                said(list, ListTool.TAG to "meeting"),
                said(count, CountTool.WHAT to "notes", CountTool.WHERE to "#meeting"),
                said(list, ListTool.FOLDER to "Templates")
            )
        )
    }
}
