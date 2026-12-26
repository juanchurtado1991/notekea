package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A dictated note is written by the code as the person said it, not stopped for lack of sources. */
class DictatedNoteTest {
    private val engine = FakeLlmEngine()
    private val request = "anota en el diario de hoy que Samuel ganó el partido de fútbol 3 a 1"

    private val composeNotes = ComposeNotesUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader()
    )

    private suspend fun composed(
        text: String,
        request: String = this.request
    ): Outcome<ActionStep, ActionProblem> = composeNotes(
        ActionStep(
            ActionKind.WRITE_FROM_NOTES,
            folder = RelativePath("Diario"),
            title = "2026-11-11",
            text = text
        ),
        TurnTask(request),
        VAULT,
        listOf(entry("Diario/2026-11-10.md"))
    )

    @Test
    fun `a note with nothing to be written from is the text the person dictated, the model not asked`() = runTest {
        val written = composed("Samuel ganó el partido de fútbol 3 a 1.")

        assertEquals(
            listOf<Any?>(
                NoteDraft(
                    RelativePath("Diario/2026-11-11.md"),
                    "# 2026-11-11\n\nSamuel ganó el partido de fútbol 3 a 1.\n"
                ),
                0
            ),
            listOf(
                (written as Outcome.Success).value.content.single(),
                engine.generated.size
            )
        )
    }

    @Test
    fun `a text of words the person did not say is not dictated, and the note still lacks its notes`() = runTest {
        assertEquals(
            Outcome.Failure(
                ActionProblem.Missing(ActionKind.WRITE_FROM_NOTES, ActionField.NOTES)
            ),
            composed("Samuel ganó el partido y metió dos goles")
        )
    }

    @Test
    fun `a text dictated in a script without spaces is the note as well`() = runTest {
        val written = composed("ボイラーの点検は金曜日", "ボイラーの点検は金曜日とメモして")

        assertEquals(
            "# 2026-11-11\n\nボイラーの点検は金曜日\n",
            (written as Outcome.Success)
                .value
                .content
                .single()
                .text
        )
    }

    // The words of the request's first line, all the model had put in the text, were the note, and what was pasted
    // under it was lost.
    @Test
    fun `a step that says only the instruction's words does not leave out the text pasted under it`() = runTest {
        val given = "The boiler is serviced on Friday, call Olga first."
        val request = "write a note called Boiler with this:\n$given"

        assertEquals(
            List(3) { "# 2026-11-11\n\n$given\n" },
            listOf("a note called Boiler", "a note called Boiler: call Olga first", "call Olga first").map { text ->
                (composed(text, request) as Outcome.Success)
                    .value
                    .content
                    .single()
                    .text
            }
        )
    }

    @Test
    fun `a dictated text is marked as the person's own`() = runTest {
        val written = composed("Samuel ganó el partido de fútbol 3 a 1.")
        assertEquals(true, (written as Outcome.Success).value.isGiven)
    }
}
