package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The note a change is to is the one the request says by its whole name, or by its day; asked on 2026-12-16. */
class SaidNoteTest {
    private val settings = FakeVaultSettingsReader(
        dailyNotes = DailyNoteSettings("Dagbok", "DD.MM.YYYY", null)
    )

    private val said = SaidNote(DailyNoteCheck(settings))

    private suspend fun isSaid(
        request: String,
        note: String,
        kind: ActionKind,
        text: String? = null,
        notes: List<String> = NOTES
    ): Boolean {
        val fields = listOfNotNull(text?.let { ActionField.TEXT to it }).toMap()
        val state = RulesOfApp.stateOf(request, emptyList(), notes.map { entry(it) })
        return said.isSaid(RelativePath(note), listOf(PlannedStep(kind, fields)), state)
    }

    // The pools of 2026-12-28: a rename that wrote the note's name asked if it was a day's note of the same month.
    @Test
    fun `a note is said by its whole name, and not by one word nor beside another named too`() = runTest {
        val asked = listOf(
            "cambia el título de jornales noviembre por Pagos" to JOBS,
            "cambia el título de los jornales por Pagos" to JOBS,
            "cambia el título de Riego por Agua" to "Finca/Riego.md",
            "cambia el título de Jornales noviembre, no el de Jornales octubre" to JOBS
        )

        assertEquals(
            listOf(true, false, false, false),
            asked.map { (request, note) -> isSaid(request, note, ActionKind.RENAME) }
        )
    }

    // The pools of 2026-12-28: a line for yesterday's journal asked if it was for the day before.
    @Test
    fun `a day's note is said by its day when a text is added to it, by the words beside the text`() = runTest {
        val asked = listOf(
            "add to yesterday's journal: Kim passed" to "Kim passed",
            "add to yesterday's journal: Kim passed" to "- kim passed",
            "add to my journal: Kim passed yesterday" to "Kim passed yesterday",
            "add to my journal that Kim did pass yesterday" to "Kim passed"
        )

        assertEquals(
            listOf(true, true, false, false),
            asked.map { (request, text) -> isSaid(request, YESTERDAY, ActionKind.APPEND_TEXT, text) }
        )
    }

    @Test
    fun `two notes of the day are a doubt, and so is a month or the day of a task or of another change`() = runTest {
        val request = "add to yesterday's notes: Kim passed"
        val text = "Kim passed"

        assertEquals(
            List(4) { false },
            listOf(
                isSaid("add to november's notes: Kim passed", "Jornales/2026-11-03.md", ActionKind.APPEND_TEXT, text),
                isSaid(request, YESTERDAY, ActionKind.APPEND_TEXT, text, NOTES + "Jobb/2026-12-15 Styrelsen.md"),
                isSaid(request, YESTERDAY, ActionKind.ADD_TASK, text),
                isSaid("set the date of the journal to yesterday", YESTERDAY, ActionKind.SET_PROPERTY)
            )
        )
    }

    private companion object {
        const val JOBS = "Jornales/Jornales noviembre.md"
        const val YESTERDAY = "Dagbok/15.12.2026.md"

        val NOTES = listOf(
            JOBS,
            "Jornales/Jornales octubre.md",
            "Jornales/2026-11-03.md",
            "Finca/Riego.md",
            YESTERDAY,
            "Dagbok/14.12.2026.md"
        )
    }
}
