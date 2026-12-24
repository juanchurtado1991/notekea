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
 * Cards named by their sections: the note's name is its outermost heading with no "# " line, and a section that tells
 * what its siblings tell of other things is named by every card of it.
 */
class CardSectionsTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()

    private val makeCards = MakeCardsUseCase(
        engine,
        GhostCardsReader(),
        store,
        NoteSections(OutlineFinder())
    )

    @Test
    fun `a card of an aspect's section is named by the note, with no heading of its name`() = runTest {
        val note = RelativePath("Recipes/Arepas.md")
        store.texts[note] =
            "## Ingredients\n\n- 2½ cups of warm water\n\n## Steps\n\nCook them five minutes a side."

        script(
            "How much warm water is needed for Arepas?",
            "Arepas Ingredients"
        )

        assertEquals(listOf(CardVerdict.KEPT), verdictsOf(note))
    }

    @Test
    fun `a card of a section among like ones names it`() = runTest {
        val note = RelativePath("Flats.md")
        store.texts[note] = "# Flats\n\n## Toledo 14\n\nRent: 900 € a month.\n\n## Delicias 40\n\nRent: 870 € a month."

        script(
            "How much is the monthly rent of the flats?",
            "Flats Delicias 40",
            listOf(2)
        )

        assertEquals(listOf(CardVerdict.UNNAMED), verdictsOf(note))
    }

    // "yes", "no", "sí" and "si" alone were known for a yes or no: "versichert: ja" was studied.
    @Test
    fun `a card whose answer is only a yes or a no, in the note's language, is not kept`() = runTest {
        val note = RelativePath("Reisen/Wohnung.md")
        store.texts[note] = "---\nversichert: ja\n---\n# Wohnung"

        script(
            "Ist die Wohnung versichert?",
            "Wohnung",
            answer = "ja",
            kind = "yes_or_no"
        )

        assertEquals(listOf(CardVerdict.UNSTUDIED), verdictsOf(note))
    }

    private suspend fun verdictsOf(note: RelativePath): List<CardVerdict> {
        val judged = makeCards.judged(VAULT, note)
        return (judged as Outcome.Success).value.map { it.verdict }
    }

    // The model chooses [lines] and writes one card with [question] and [subject] for each, whose answer the line
    // backs unless [answer] is given; every card is of [kind].
    private fun script(
        question: String,
        subject: String,
        lines: List<Int> = listOf(1),
        answer: String? = null,
        kind: String = CardKind.KNOWLEDGE.id
    ) {
        engine.scoreOf = { _, _ -> 2f }

        engine.reply = { messages ->
            val task = messages.first().text
            val line = messages.last().text.substringAfter("Line: ")
            val said = answer ?: ANSWER.find(line)?.value.orEmpty()

            when {
                task.startsWith(CHOOSING) -> "{\"language\":\"English\",\"lines\":$lines}"
                task.startsWith(SORTING) -> "{\"kind\":\"$kind\"}"
                else -> "{\"cards\":[{\"subject\":\"$subject\",\"question\":\"$question\",\"answer\":\"$said\"}]}"
            }
        }
    }

    private companion object {
        const val CHOOSING = "You choose the lines"
        const val SORTING = "You sort a study flashcard"
        val ANSWER = Regex("\\d+[^ ]* (cups|€)")
    }
}
