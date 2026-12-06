package app.notekea.suggestions.presentation

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmModelInfo
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.FactCheck
import app.notekea.suggestions.domain.FactLines
import app.notekea.suggestions.domain.FolderChoice
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.SuggestionFixtures.lookOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the model is asked of the vault: only the lines the linked note speaks of, once each, never by the small one. */
class ModelLooksTest {
    private val engine = FakeLlmEngine()

    private val looks = ModelLooks(
        factLines = FactLines(linkFinder = JetBrainsMarkdownLinkFinder()),
        factCheck = FactCheck(llmEngine = engine),
        folderChoice = FolderChoice(llmEngine = engine),
        llmEngine = engine
    )

    private val look = lookOf(
        texts = mapOf(
            "Money/Budget.md" to "Rent for [[Flat]] is 1200 euros a month.\nBought [[Flat]] curtains.",
            "Homes/Flat.md" to "The flat's rent is 1350 euros a month, paid on the 1st.",
            "Homes/Garden.md" to "A garden."
        )
    )

    @Test
    fun `a line the linked note speaks of is asked once, and told when the model says yes`() = runTest {
        engine.reply = { "Yes" }
        val kinds = setOf(SuggestionKind.CONTRADICTIONS)
        val first = looks.of(look = look, kinds = kinds, isAsking = true)
        val again = looks.of(look = look, kinds = kinds, isAsking = true)
        val told = first.map { (it as Suggestion.Contradiction).words }

        assertEquals(
            expected = listOf<Any>(listOf("Rent for [[Flat]] is 1200 euros a month."), 1, first),
            actual = listOf(told, engine.generated.size, again)
        )
    }

    @Test
    fun `the small model and a hidden tab ask nothing`() = runTest {
        engine.reply = { "Yes" }
        val kinds = setOf(SuggestionKind.CONTRADICTIONS)
        looks.of(look = look, kinds = kinds, isAsking = false)
        engine.readiness = Outcome.Success(value = LlmModelInfo(isSmall = true))
        looks.of(look = look, kinds = kinds, isAsking = true)
        assertEquals(expected = 0, actual = engine.generated.size)
    }
}
