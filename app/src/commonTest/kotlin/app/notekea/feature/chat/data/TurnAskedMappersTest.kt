package app.notekea.feature.chat.data

import app.notekea.feature.chat.domain.conversation.TurnAsked
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnAskedMappersTest {
    @Test
    fun `what was pasted in each message is still told apart when the chat is opened again`() {
        val task = TurnTask("resume:\n\nUna lista", pasted = listOf("Una lista")).goingOn("Hola\n\nadiós", emptyList())
        val asked = TurnAsked(task)
        assertEquals(asked, TurnAskedMappers.toDomain(TurnAskedMappers.toStored(asked)))
    }
}
