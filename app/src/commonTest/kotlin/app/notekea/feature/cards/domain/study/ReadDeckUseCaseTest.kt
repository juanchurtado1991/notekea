package app.notekea.feature.cards.domain.study

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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
