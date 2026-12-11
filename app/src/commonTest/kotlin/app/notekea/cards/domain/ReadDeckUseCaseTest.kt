package app.notekea.cards.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which notes' cards make the deck Study reads (4.6). */
class ReadDeckUseCaseTest {
    private val store = FakeNoteContentStore()

    // The code review of 2026-12-11: a deck under the tag, as the Spaced Repetition plugin lays them out, had no cards.
    @Test
    fun `a deck under the tag counts, and another tag that starts the same does not`() = runTest {
        val notes = listOf(
            entry(path = "Math.md", metadata = tags("flashcards/math")),
            entry(path = "Old.md", metadata = tags("flashcards-old"))
        )

        notes.forEach {
            store.texts[it.file.path] = "#${it.metadata.tags.single()}\nTwo plus two::Four"
        }

        val deck = ReadDeckUseCase(noteContentStore = store)(vaultPath = VAULT, notes = notes)

        assertEquals(
            expected = listOf("Math.md"),
            actual = deck.map { it.note.value }
        )
    }
}
