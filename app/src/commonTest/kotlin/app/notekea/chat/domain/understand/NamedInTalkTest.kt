package app.notekea.chat.domain.understand

import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "pensandolo bien dune es un 4" was talk, and told as done with nothing changed (practice, 2026-12-18). Step 9 of the
 * review of 2026-12-19: what tells it from thanks is the change the request was read to ask, not a figure it writes.
 */
class NamedInTalkTest {
    private val notes = listOf(
        entry("Books/Dune.md"),
        entry("Projects/Garden plan.md"),
        entry("Projects/Plan B.md"),
        entry("Journal/2026-10-20.md"),
        entry("Books/The Pragmatic Programmer.md")
    )

    // Each message with whether it opens the chat or was read as asking a change.
    @Test
    fun `a note named with a change asked, or at the chat's start, is no talk, thanks for it later are`() {
        val told = listOf(
            "pensandolo bien dune es un 4" to true,
            "ya terminé dune" to true,
            "gracias por lo de Dune" to false,
            "hola, qué plan hay?" to true,
            "gracias, feliz 2026!" to false,
            "ya terminé the pragmatic programmer" to true
        ).map { (task, isTold) -> NamedInTalk.isIn(task, notes, isTold) }

        assertEquals(
            listOf(true, true, false, false, false, true),
            told
        )
    }

    @Test
    fun `talk is a change's work when it names a note and was read as asking one, a figure alone is not`() {
        val talk = TurnRoute(WorkKind.TALK, null)
        val rated = Asked("", setOf(AskedChange.PROPERTY))
        val thanks = Asked("", emptySet())

        val kinds = listOf(
            "pensandolo bien dune es un 4" to rated,
            "dune tiene 4 estrellas, qué bien" to thanks
        ).map { (task, asked) ->
            NamedInTalk
                .routed(
                    talk.copy(asked = asked),
                    task,
                    notes,
                    false
                ).kind
        }

        assertEquals(
            listOf(WorkKind.ORGANIZE, WorkKind.TALK),
            kinds
        )
    }
}
