package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class WrittenPropertiesTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val dune = RelativePath("Books/Dune.md")

    private val composer = ComposeNotesUseCase(
        engine,
        NoteTextCache(store),
        GhostTextNotesReader(),
        GhostModelJson()
    )

    @Test
    fun `a note written from notes is given their properties`() = runTest {
        store.texts[dune] = "---\nauthor: Frank Herbert\n---\n# Dune\n\nA desert planet."
        engine.reply = { "- Dune, by Frank Herbert" }

        val book = entry(
            dune.value,
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(NoteProperty("author", PropertyValue.Text("Frank Herbert")))
            )
        )

        composer(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                title = "Books",
                text = "the books, each with its author",
                notes = listOf(dune)
            ),
            TurnTask("make a note that lists my books with their authors"),
            VAULT,
            listOf(book)
        )

        val given = engine.generated.flatten().joinToString("\n") { it.text }

        assertTrue("author: Frank Herbert" in given)
    }
}
