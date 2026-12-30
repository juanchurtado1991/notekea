package app.notekea.chat.data

import app.notekea.chat.domain.conversation.TurnItem
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change a turn prepared still reads as a change, not "Looked at …", once the chat opens again. */
class TurnItemCallTest {
    @Test
    fun `a move that prepared a change is kept as one in the history`() {
        val call = TurnItem.Call("write_note", "Perfil", true)

        assertEquals(
            call,
            TurnItemMappers.toDomain(TurnItemMappers.toStored(call))
        )
    }
}
