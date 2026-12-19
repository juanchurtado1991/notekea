package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A pasted text turned into notes (3.9): a note per topic and the folder's index, each path written once. */
class NotesFromTextIndexTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        notesReader = GhostTextNotesReader()
    )

    // The code review of 2026-12-01: a part titled as the folder took the index's path, and the plan never ran.
    @Test
    fun `a part titled as the folder is the index's own text, written once beside the links to the others`() =
        runTest {
            engine.reply = { NOTES }

            val step = ActionStep(
                kind = ActionKind.NOTES_FROM_TEXT,
                folder = RelativePath(value = "Garden")
            )

            val written = compose(step, PASTED, VAULT, emptyList()) as Outcome.Success
            val content = written.value.content

            assertEquals(
                expected = listOf(
                    listOf("Garden/Garden.md", "Garden/Tomatoes.md"),
                    "# Garden\n\nA small plot behind the house.\n\n- [[Tomatoes]]\n"
                ),
                actual = listOf(content.map { it.path.value }, content.first().text)
            )
        }

    private companion object {
        const val PASTED = "The garden is a small plot behind the house.\n\n" +
            "Tomatoes want six hours of sun and deep watering twice a week."

        const val NOTES =
            """{"notes":[{"title":"garden","text":"A small plot behind the house."},""" +
                """{"title":"Tomatoes","text":"Six hours of sun, deep watering twice a week."}]}"""
    }
}
