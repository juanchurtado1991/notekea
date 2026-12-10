package app.notekea.chat.domain.tool

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.tool.reading.ListTool
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The third held-out batch, 2026-12-10: "how many meetings did I have in october?" left out the Vendor call, whose
 * date only its property wrote. A folder's list gives a date property with its day.
 */
class ListDatesTest {
    @Test
    fun `a folder's list gives a date property with its day, another property by its name`() =
        runTest {
            val vendor = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "date",
                        value = PropertyValue.Date(date = CalendarDate(2026, 10, 22))
                    ),
                    NoteProperty(
                        key = "vendor",
                        value = PropertyValue.Text(text = "Stone & Co")
                    )
                )
            )

            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(entry(path = "Meetings/Vendor call.md", metadata = vendor)),
                task = "how many meetings did I have in october?",
                openNote = null
            )

            val listed = ListTool(actionRunner = FakeActionRunner())
                .run(
                    call = ToolCall(
                        name = ListTool.NAME,
                        arguments = mapOf("folder" to "Meetings")
                    ),
                    context = context
                )
                .forModel

            assertEquals(
                expected = "list, 1 notes in \"Meetings\":\nMeetings/Vendor call (date 2026-10-22, vendor)",
                actual = listed
            )
        }

    private companion object {
        val OCTOBER_22 = CalendarDate(year = 2026, month = 10, day = 22)
    }
}
