package app.notekea.chat.domain.loop.route

import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/** "pensandolo bien dune es un 4" was talk, and told as done with nothing changed (practice, 2026-12-18). */
class NamedInTalkTest {
    @Test
    fun `a note named with a figure, or at the chat's start, is no talk, thanks for it later are`() {
        val notes = listOf(entry(path = "Books/Dune.md"), entry(path = "Projects/Garden plan.md"))

        val told = listOf(
            "pensandolo bien dune es un 4" to false,
            "ya terminé dune" to true,
            "gracias por lo de Dune" to false,
            "hola, qué plan hay?" to true
        ).map { (task, isFirst) -> NamedInTalk.isIn(task = task, notes = notes, isFirst = isFirst) }

        assertEquals(
            expected = listOf(true, true, false, false),
            actual = told
        )
    }
}
