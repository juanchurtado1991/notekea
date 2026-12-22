package app.notekea.chat.data

import app.notekea.chat.domain.conversation.TurnItem
import kotlin.test.Test
import kotlin.test.assertEquals

/** The review of 2026-12-07: a change a turn prepared read "Looked at …" once the chat was opened again. */
class TurnItemCallTest {
    @Test
    fun `a move that prepared a change is kept as one in the history`() {
        val call = TurnItem.Call("write_note", "Perfil", true)

        assertEquals(
            call,
            TurnItemMappers.toDomain(TurnItemMappers.toDto(call))
        )
    }
}
