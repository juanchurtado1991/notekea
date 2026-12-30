package app.notekea.feature.chat.data

import app.notekea.feature.chat.domain.conversation.TurnItem
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnItemCallTest {
    @Test
    fun `a move that prepared a change is kept as one in the history`() {
        val call = TurnItem.Call("write_note", "Perfil", true)

        assertEquals(call, TurnItemMappers.toDomain(TurnItemMappers.toStored(call)))
    }
}
