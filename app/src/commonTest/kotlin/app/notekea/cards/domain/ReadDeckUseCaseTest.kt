package app.notekea.cards.domain

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadDeckUseCaseTest {
    private val store = FakeNoteContentStore()

    @Test
    fun `a note tagged under flashcards is a deck too`() = runTest {
        val nested = RelativePath("Spanish.md")
        store.texts[nested] = "#flashcards/spanish\nPerro::Dog"

        val tagged = entry(path = nested.value).let {
            it.copy(metadata = it.metadata.copy(textTags = listOf("flashcards/spanish")))
        }

        val deck = ReadDeckUseCase(noteContentStore = store)("/vault", listOf(tagged))

        assertEquals(listOf("Perro"), deck.map { it.question })
    }
}
