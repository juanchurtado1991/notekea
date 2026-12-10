package app.notekea.cards.domain

import app.notekea.cards.data.GhostCardsReader
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The held-out suite of 2026-12-09: "flashcards de las arepas, siempre olvido cuánta agua" got one card, on the rest,
 * as what the person asked never reached the choice of lines. It does now.
 */
class CardsAskedTest {
    @Test
    fun `what the person asked to study reaches the choice of lines`() = runTest {
        val store = FakeNoteContentStore()
        val engine = FakeLlmEngine()
        val note = RelativePath(value = "Recipes/Arepas.md")
        store.texts[note] = "# Arepas\n\n- 2½ cups of warm water\n\nLet it rest five minutes."

        MakeCardsUseCase(
            llmEngine = engine,
            reader = GhostCardsReader(),
            noteContentStore = store,
            noteSections = NoteSections(outlineFinder = OutlineFinder())
        )(vaultPath = VAULT, note = note, asked = "siempre olvido cuánta agua")

        val worth = engine.generated.first().last().text
        assertTrue(actual = "The person asked: \"siempre olvido cuánta agua\"" in worth)
    }
}
