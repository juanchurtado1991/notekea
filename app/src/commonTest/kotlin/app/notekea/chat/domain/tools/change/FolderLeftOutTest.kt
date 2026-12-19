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
        vaultPath = VAULT,
        notes = listOf(entry(path = "Home.md")),
        task = task,
        openNote = null,
        reading = Asked(web = "", changes = setOf(AskedChange.NEW_NOTE), place = place)
    )

    private fun folder() = ToolCall(
        name = ChangeTools.createFolder.name,
        arguments = mapOf("folder" to "Note Overview")
    )

    @Test
    fun `a folder no one named is asked for alone, and left out beside the note asked unless a folder is`() =
        runTest {
            val alone = ChangeTools
                .createFolder
                .run(call = folder(), context = contextOf())
                .forModel

            val context = contextOf()

            ChangeTools.createNote.run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf("title" to "Note Overview")
                ),
                context = context
            )

            val beside = ChangeTools.createFolder.run(call = folder(), context = context).forModel

            // A folder the person asks for without its name is still asked about, beside the note.
            val asked = contextOf(
                task = "make a note of that and put it in a new subfolder",
                place = "in a new subfolder"
            )

            ChangeTools.createNote.run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf("title" to "Note Overview")
                ),
                context = asked
            )

            val askedFolder = ChangeTools
                .createFolder
                .run(call = folder(), context = asked)
                .forModel

            assertEquals(
                expected = listOf(true, false, true, 1, true),
                actual = listOf(
                    "ask_user" in alone,
                    "ask_user" in beside,
                    "propose" in beside,
                    context.work.changes.size,
                    "ask_user" in askedFolder
                )
            )
        }
}
