package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A refusal says itself whether it sends the model to the person: unmarked, the question is held as needless. */
class AskingRefusalTest {
    private suspend fun isAsking(tool: ChangeTool, vararg arguments: Pair<String, String>): Boolean = tool
        .run(
            ToolCall(tool.name, mapOf(*arguments)),
            ToolContext(VAULT, listOf(entry("ask_user.md")), TurnTask("make a note about ask_user"), null)
        ).isAsking

    // Read from the refusal's text, a note of the tool's own name marked it as asking.
    @Test
    fun `a refusal is asking by what it tells, never by a name it writes`() = runTest {
        assertEquals(
            listOf(true, true, false),
            listOf(
                isAsking(ChangeTools.createFolder, "folder" to "Ideas"),
                isAsking(ChangeTools.addTag, "notes" to "Nowhere", "tag" to "x"),
                isAsking(ChangeTools.createNote, "title" to "ask_user")
            )
        )
    }
}
