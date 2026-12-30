package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ShowToolTest {
    @Test
    fun `a note the vault does not have is said in words`() = runTest {
        val shown = ShowTools.of { true }.first().shown(
            ToolCall("open_note", mapOf("note" to "Nowhere")),
            ToolContext(VAULT, emptyList(), TurnTask("open Nowhere"), null)
        )

        assertEquals(
            Outcome.Failure(
                ToolResult("(open_note: not shown, no note is named \"Nowhere\". Correct it and call open_note again.)")
            ),
            shown
        )
    }
}
