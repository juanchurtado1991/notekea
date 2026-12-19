package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Dogfood of 2026-12-07: "a note that lists the books in my Books folder, each with its author" was written without
 * one, though each book's author is in its frontmatter. A note is written from its properties as well as its text.
 */
class WrittenPropertiesTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val dune = RelativePath(value = "Books/Dune.md")

    private val composer = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = store),
        notesReader = GhostTextNotesReader()
    )

    @Test
    fun `a note written from notes is given their properties`() = runTest {
        store.texts[dune] = "---\nauthor: Frank Herbert\n---\n# Dune\n\nA desert planet."
        engine.reply = { "- Dune, by Frank Herbert" }

        val book = entry(
            path = dune.value,
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "author",
                        value = PropertyValue.Text(text = "Frank Herbert")
                    )
                )
            )
        )

        composer(
            step = ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                title = "Books",
                text = "the books, each with its author",
                notes = listOf(dune)
            ),
            request = "make a note that lists my books with their authors",
            vaultPath = VAULT,
            notes = listOf(book)
        )

        val given = engine.generated.flatten().joinToString(separator = "\n") { it.text }

        assertTrue(actual = "author: Frank Herbert" in given)
    }
}
