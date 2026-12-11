package app.notekea.cards.domain

import app.notekea.cards.data.GhostCardsReader
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The review of 2026-12-11 of the cards named by their sections: the note's name is its outermost heading with no
 * "# " line, and a section that tells what its siblings tell of other things is named by every card of it.
 */
class CardSectionsTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()

    private val makeCards = MakeCardsUseCase(
        llmEngine = engine,
        reader = GhostCardsReader(),
        noteContentStore = store,
        noteSections = NoteSections(outlineFinder = OutlineFinder())
    )

    @Test
    fun `a card of an aspect's section is named by the note, with no heading of its name`() =
        runTest {
            val note = RelativePath(value = "Recipes/Arepas.md")
            store.texts[note] = "## Ingredients\n\n- 2½ cups of warm water\n\n## Steps\n\nCook them five minutes a side."

            script(
                question = "How much warm water is needed for Arepas?",
                subject = "Arepas Ingredients"
            )

            assertEquals(expected = listOf(CardVerdict.KEPT), actual = verdictsOf(note = note))
        }

    @Test
    fun `a card of a section among like ones names it`() = runTest {
        val note = RelativePath(value = "Flats.md")
        store.texts[note] = "# Flats\n\n## Toledo 14\n\nRent: 900 € a month.\n\n## Delicias 40\n\nRent: 870 € a month."

        script(
            question = "How much is the monthly rent of the flats?",
            subject = "Flats Delicias 40",
            lines = listOf(2)
        )

        assertEquals(expected = listOf(CardVerdict.UNNAMED), actual = verdictsOf(note = note))
    }

    private suspend fun verdictsOf(note: RelativePath): List<CardVerdict> {
        val judged = makeCards.judged(vaultPath = VAULT, note = note)
        return (judged as Outcome.Success).value.map { it.verdict }
    }

    // The model chooses [lines] and writes one card with [question] and [subject] for each, whose answer the line
    // backs; every card is knowledge.
    private fun script(question: String, subject: String, lines: List<Int> = listOf(1)) {
        engine.scoreOf = { _, _ -> 2f }

        engine.reply = { messages ->
            val task = messages.first().text
            val line = messages.last().text.substringAfter(delimiter = "Line: ")
            val answer = ANSWER.find(input = line)?.value.orEmpty()

            when {
                task.startsWith(prefix = CHOOSING) -> "{\"language\":\"English\",\"lines\":$lines}"
                task.startsWith(prefix = SORTING) -> "{\"kind\":\"${CardKind.KNOWLEDGE.id}\"}"
                else -> "{\"cards\":[{\"subject\":\"$subject\",\"question\":\"$question\",\"answer\":\"$answer\"}]}"
            }
        }
    }

    private companion object {
        const val CHOOSING = "You choose the lines"
        const val SORTING = "You sort a study flashcard"
        val ANSWER = Regex(pattern = "\\d+[^ ]* (cups|€)")
    }
}
