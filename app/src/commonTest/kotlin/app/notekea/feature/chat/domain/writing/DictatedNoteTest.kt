package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class DictatedNoteTest {
    private val engine = FakeLlmEngine()
    private val request = "anota en el diario de hoy que Samuel ganó el partido de fútbol 3 a 1"

    private val composeNotes = ComposeNotesUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader(),
        GhostModelJson()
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
            listOf((written as Outcome.Success).value.content.single(), engine.generated.size)
        )
    }

    @Test
    fun `a text of words the person did not say is not dictated, and the note still lacks its notes`() = runTest {
        assertEquals(
            Outcome.Failure(ActionProblem.Missing(ActionKind.WRITE_FROM_NOTES, ActionField.NOTES)),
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
