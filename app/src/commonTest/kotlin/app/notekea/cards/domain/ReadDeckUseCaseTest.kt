package app.notekea.cards.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Study's deck is read from the notes the rest of the app calls decks. */
class ReadDeckUseCaseTest {
    private val store = FakeNoteContentStore()

    // The code review of 2026-12-20: Study skipped "#flashcards/spanish", which Suggestions counted as a deck.
    @Test
    fun `a note tagged under flashcards is a deck too`() = runTest {
        val nested = RelativePath(value = "Spanish.md")
        store.texts[nested] = "#flashcards/spanish\nPerro::Dog"

        val tagged = entry(path = nested.value).let {
            it.copy(metadata = it.metadata.copy(textTags = listOf("flashcards/spanish")))
        }

        val deck = ReadDeckUseCase(noteContentStore = store)(
            vaultPath = "/vault",
            notes = listOf(tagged)
        )

        assertEquals(
            expected = listOf("Perro"),
            actual = deck.map { it.question }
        )
    }
}
