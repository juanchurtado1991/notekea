package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The note a change is to is the one the request says by its whole name. */
class SaidNoteTest {
    private fun isSaid(request: String, note: String): Boolean {
        val state = RulesOfApp.stateOf(request, emptyList(), NOTES.map { entry(it) })
        return SaidNote.isSaid(RelativePath(note), listOf(PlannedStep(ActionKind.RENAME)), state)
    }

    // The pools of 2026-12-28: a rename that wrote the note's name asked if it was a day's note of the same month.
    @Test
    fun `a note is said by its whole name, and not by one word nor beside another named too`() {
        val asked = listOf(
            "cambia el título de jornales noviembre por Pagos" to JOBS,
            "cambia el título de los jornales por Pagos" to JOBS,
            "cambia el título de Riego por Agua" to "Finca/Riego.md",
            "cambia el título de Jornales noviembre, no el de Jornales octubre" to JOBS
        )

        assertEquals(
            listOf(true, false, false, false),
            asked.map { (request, note) -> isSaid(request, note) }
        )
    }

    private companion object {
        const val JOBS = "Jornales/Jornales noviembre.md"

        val NOTES = listOf(
            JOBS,
            "Jornales/Jornales octubre.md",
            "Jornales/2026-11-03.md",
            "Finca/Riego.md"
        )
    }
}
