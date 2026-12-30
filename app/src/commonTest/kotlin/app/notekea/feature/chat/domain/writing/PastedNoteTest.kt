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
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class PastedNoteTest {
    private val pasted = "# Setup\n\n```sh\n# install it first\nmake install\n```\n\nSee [[Deploy guide]]."

    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    private val composeNotes = ComposeNotesUseCase(
        engine,
        NoteTextCache(store),
        GhostTextNotesReader(),
        GhostModelJson()
    )

    @Test
    fun `a pasted text is the note's text as written, its headings, code and links kept`() = runTest {
        val written = composeNotes(
            ActionStep(ActionKind.CREATE_NOTE, title = "Install notes"),
            TurnTask("make a note Install notes with this:\n$pasted"),
            VAULT,
            listOf(entry("Home.md"))
        )

        assertEquals(
            NoteDraft(RelativePath("Install notes.md"), "# Install notes\n\n$pasted\n"),
            (written as Outcome.Success).value.content.single()
        )
    }

    @Test
    fun `a pasted text is marked as the person's own`() = runTest {
        val written = composeNotes(
            ActionStep(ActionKind.CREATE_NOTE, title = "Install notes"),
            TurnTask("make a note Install notes with this:\n$pasted"),
            VAULT,
            emptyList()
        )

        assertEquals(true, (written as Outcome.Success).value.isGiven)
    }

    @Test
    fun `the text given is kept when the notes named beside it hold nothing of it, though that reply lacks its end`() =
        runTest {
            store.texts[LOCAL_AI] = "A model that runs at home."

            engine.reply = {
                val isAsked = engine.options.last().jsonSchema != null
                if (isAsked) "{\n  \"holds\": \"nothing\"" else "| Ana | livro |"
            }

            val written = composeNotes(
                ActionStep(
                    ActionKind.WRITE_FROM_NOTES,
                    listOf(LOCAL_AI),
                    title = "Presentes",
                    text = "A list of presents"
                ),
                TurnTask("cria uma nota Presentes:\nlivro pra Ana, planta pra Marta"),
                VAULT,
                listOf(entry(LOCAL_AI.value))
            )

            assertEquals(
                "# Presentes\n\nlivro pra Ana, planta pra Marta\n",
                (written as Outcome.Success)
                    .value.content
                    .single()
                    .text
            )
        }

    private companion object {
        val LOCAL_AI = RelativePath("Ideas/Local AI.md")
    }
}
