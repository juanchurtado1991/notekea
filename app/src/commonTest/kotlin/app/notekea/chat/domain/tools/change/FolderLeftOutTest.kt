package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 12 (2026-12-11): "ok save that" made the note of the overview, then called create_folder of its title, was
 * told to ask the person its name, and asked where to save the note. Beside a change asked, it is left out.
 */
class FolderLeftOutTest {
    private fun contextOf(
        task: String = "ok save that\n\nYour notes: Books, Meetings and Recipes.",
        place: String = ""
    ) = ToolContext(
        VAULT,
        listOf(entry("Home.md")),
        task,
        null,
        reading = Asked("", setOf(AskedChange.NEW_NOTE), place = place)
    )

    private fun folder() = ToolCall(
        ChangeTools.createFolder.name,
        mapOf("folder" to "Note Overview")
    )

    @Test
    fun `a folder no one named is asked for alone, and left out beside the note asked unless a folder is`() = runTest {
        val alone = ChangeTools
            .createFolder
            .run(folder(), contextOf())
            .forModel

        val context = contextOf()

        ChangeTools.createNote.run(
            ToolCall(
                ChangeTools.createNote.name,
                mapOf("title" to "Note Overview")
            ),
            context
        )

        val beside = ChangeTools.createFolder.run(folder(), context).forModel

        // A folder the person asks for without its name is still asked about, beside the note.
        val asked = contextOf(
            "make a note of that and put it in a new subfolder",
            "in a new subfolder"
        )

        ChangeTools.createNote.run(
            ToolCall(
                ChangeTools.createNote.name,
                mapOf("title" to "Note Overview")
            ),
            asked
        )

        val askedFolder = ChangeTools
            .createFolder
            .run(folder(), asked)
            .forModel

        assertEquals(
            listOf(true, false, true, 1, true),
            listOf(
                "ask_user" in alone,
                "ask_user" in beside,
                "propose" in beside,
                context.work.changes.size,
                "ask_user" in askedFolder
            )
        )
    }
}
