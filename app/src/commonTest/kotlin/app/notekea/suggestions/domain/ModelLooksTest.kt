package app.notekea.suggestions.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.SuggestionFixtures.lookOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the model is asked: only when asked, the lines the linked note speaks of, once each, never the small one. */
class ModelLooksTest {
    private val engine = FakeLlmEngine()
    private val kinds = setOf(SuggestionKind.CONTRADICTIONS)

    private val looks = ModelLooks(
        FactLines(JetBrainsMarkdownLinkFinder()),
        FactCheck(engine),
        FolderChoice(engine),
        engine
    )

    private val look = lookOf(
        mapOf(
            "Money/Budget.md" to "$RENT\nBought [[Flat]] curtains.",
            "Homes/Flat.md" to "The flat's rent is 1350 euros a month, paid on the 1st.",
            "Homes/Garden.md" to "A garden."
        )
    )

    @Test
    fun `nothing is asked until asked, then a line once, kept and told when the model says yes`() = runTest {
        engine.reply = { "Yes" }

        val before = looks.of(look, kinds)

        looks.ask(look, kinds) {}
        looks.ask(look, kinds) {}

        val told = looks.of(look, kinds).suggestions.map {
            (it as Suggestion.Contradiction).words
        }

        assertEquals(
            listOf<Any>(ModelLooks.Said(emptyList(), true), listOf(RENT), 1),
            listOf(before, told, engine.generated.size)
        )
    }

    @Test
    fun `a failing model keeps nothing`() = runTest {
        engine.failure = LlmError.NoModel
        val failed = looks.ask(look, kinds) {}

        assertEquals(
            listOf<Any>(ModelLook.FAILED, true),
            listOf(failed, looks.of(look, kinds).hasQuestions)
        )
    }

    // The words were split without folding accents: a line without them was not taken for the same thing.
    @Test
    fun `a line is on the same thing whatever its accents`() {
        val texts = mapOf(
            "Dinero.md" to "La pensión de [[Piso]] más línea: 40 euros.",
            "Piso.md" to "Pension y linea, 45 al mes."
        )

        val lines = FactLines(JetBrainsMarkdownLinkFinder()).of(lookOf(texts))

        assertEquals(listOf("Pension y linea, 45 al mes."), lines.map { it.excerpt })
    }

    private companion object {
        const val RENT = "Rent for [[Flat]] is 1200 euros a month."
    }
}
