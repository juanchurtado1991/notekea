package app.notekea.chat.domain.plan

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A pasted text the task wants as one note, titled: one note at the vault's root, no folder and no index. */
class NotesFromTextOneNoteTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        notesReader = GhostTextNotesReader()
    )

    @Test
    fun `a titled step writes the whole text as one note, asked for one note only`() = runTest {
        engine.reply = { NOTE }

        val step = ActionStep(
            kind = ActionKind.NOTES_FROM_TEXT,
            folder = RelativePath(value = "Garden"),
            title = "Garden"
        )

        val written = compose(step, PASTED, VAULT, emptyList()) as Outcome.Success
        val content = written.value.content

        assertEquals(
            expected = listOf(
                listOf("Garden.md"),
                "# Garden\n\nA small plot behind the house; tomatoes want six hours of sun.\n",
                true
            ),
            actual = listOf(
                content.map { it.path.value },
                content.single().text,
                engine.options.single().jsonSchema?.contains("\"maxItems\":1,")
            )
        )
    }

    private companion object {
        const val PASTED = "The garden is a small plot behind the house.\n\n" +
            "Tomatoes want six hours of sun and deep watering twice a week."

        const val NOTE = """{"notes":[{"title":"Garden","text":"A small plot behind the house; """ +
            """tomatoes want six hours of sun."}]}"""
    }
}
