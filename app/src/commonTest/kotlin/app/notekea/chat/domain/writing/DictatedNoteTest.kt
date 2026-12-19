package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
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

/**
 * The dictated diary note (dev exam Familia, the developer's choice of 2026-12-02): a note with nothing to be written
 * from stopped the turn; it is what the person dictated, written by the code as they said it.
 */
class DictatedNoteTest {
    private val engine = FakeLlmEngine()
    private val request = "anota en el diario de hoy que Samuel ganó el partido de fútbol 3 a 1"

    private val composeNotes = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        notesReader = GhostTextNotesReader()
    )

    private suspend fun composed(text: String): Outcome<ActionStep, ActionProblem> = composeNotes(
        step = ActionStep(
            kind = ActionKind.WRITE_FROM_NOTES,
            folder = RelativePath(value = "Diario"),
            title = "2026-11-11",
            text = text
        ),
        request = request,
        vaultPath = VAULT,
        notes = listOf(entry(path = "Diario/2026-11-10.md"))
    )

    @Test
    fun `a note with nothing to be written from is the text the person dictated, the model not asked`() =
        runTest {
            val written = composed(text = "Samuel ganó el partido de fútbol 3 a 1.")

            assertEquals(
                expected = listOf<Any?>(
                    NoteDraft(
                        path = RelativePath(value = "Diario/2026-11-11.md"),
                        text = "# 2026-11-11\n\nSamuel ganó el partido de fútbol 3 a 1.\n"
                    ),
                    0
                ),
                actual = listOf(
                    (written as Outcome.Success).value.content.single(),
                    engine.generated.size
                )
            )
        }

    @Test
    fun `a text of words the person did not say is not dictated, and the note still lacks its notes`() =
        runTest {
            assertEquals(
                expected = Outcome.Failure(
                    error = ActionProblem.Missing(ActionKind.WRITE_FROM_NOTES, ActionField.NOTES)
                ),
                actual = composed(text = "Samuel ganó el partido y metió dos goles")
            )
        }
}
