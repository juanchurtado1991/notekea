package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.AskedChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class FolderLeftOutTest {
    private fun contextOf(
        task: String = "ok save that\n\nYour notes: Books, Meetings and Recipes.",
        place: String = ""
    ) = ToolContext(
        VAULT,
        listOf(entry("Home.md")),
        TurnTask(task),
        null,
        reading = Asked("", setOf(AskedChange.NEW_NOTE), place = place)
    )

    private suspend fun createdFolder(context: ToolContext): String =
        replyOf(ChangeTools.createFolder, context, "folder" to "Note Overview")

    @Test
    fun `a folder no one named is asked for alone, and left out beside the note asked unless a folder is`() = runTest {
        val alone = createdFolder(contextOf())

        val context = contextOf()

        ChangeTools.createNote.run(ToolCall(ChangeTools.createNote.name, mapOf("title" to "Note Overview")), context)

        val beside = createdFolder(context)

        val asked = contextOf("make a note of that and put it in a new subfolder", "in a new subfolder")

        ChangeTools.createNote.run(ToolCall(ChangeTools.createNote.name, mapOf("title" to "Note Overview")), asked)

        val askedFolder = createdFolder(asked)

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
