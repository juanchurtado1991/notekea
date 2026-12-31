package app.notekea.feature.chat.domain.turn

import app.notekea.feature.chat.domain.guards.RulesOfApp
import app.notekea.feature.chat.domain.understand.Asked
import kotlin.test.Test
import kotlin.test.assertEquals

class ShortOfWholeTest {
    private fun shortOf(task: TurnTask, short: String): String = RulesOfApp
        .stateOf(task.said, emptyList(), reading = Asked("", emptySet(), short), task = task)
        .short

    @Test
    fun `words that are the whole request are what it asks for, not how short to be`() {
        val asked = listOf(
            TurnTask("Resúmela") to "Resúmela",
            TurnTask("Zusammenfassen!") to "zusammenfassen",
            TurnTask("Resúmela en dos frases") to "en dos frases"
        )

        assertEquals(listOf("", "", "en dos frases"), asked.map { (task, short) -> shortOf(task, short) })
    }

    @Test
    fun `it is so too once the person has said which note was meant`() {
        val note = "Reuniones/Reunión A"
        val asked = TurnTask("Resúmela").answered("¿Cuál?", note, listOf(note, "Reuniones/Reunión B"))
        assertEquals("", shortOf(asked, "Resúmela"))
    }

    @Test
    fun `a message on an earlier one may ask only to be shorter`() {
        val task = TurnTask("What was decided?", after = listOf(TaskPart.GoesOn("in one line")))
        assertEquals("in one line", shortOf(task, "in one line"))
    }
}
