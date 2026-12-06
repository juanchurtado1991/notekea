package app.notekea.suggestions.presentation

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmModelInfo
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

/** What the model is asked: only when asked, the lines the linked note speaks of, once each, never the small one. */
class ModelLooksTest {
    private val engine = FakeLlmEngine()
    private val kinds = setOf(SuggestionKind.CONTRADICTIONS)

    private val looks = ModelLooks(
        factLines = FactLines(linkFinder = JetBrainsMarkdownLinkFinder()),
        factCheck = FactCheck(llmEngine = engine),
        folderChoice = FolderChoice(llmEngine = engine),
        llmEngine = engine
    )

    private val look = lookOf(
        texts = mapOf(
            "Money/Budget.md" to "$RENT\nBought [[Flat]] curtains.",
            "Homes/Flat.md" to "The flat's rent is 1350 euros a month, paid on the 1st.",
            "Homes/Garden.md" to "A garden."
        )
    )

    @Test
    fun `nothing is asked until asked, then a line once, kept and told when the model says yes`() =
        runTest {
            engine.reply = { "Yes" }

            val before = looks.of(
                look = look,
                kinds = kinds
            ) to looks.hasQuestions(look = look, kinds = kinds)

            looks.ask(look = look, kinds = kinds) {}
            looks.ask(look = look, kinds = kinds) {}

            val told = looks.of(look = look, kinds = kinds).map {
                (it as Suggestion.Contradiction).words
            }

            assertEquals(
                expected = listOf<Any>(emptyList<Suggestion>() to true, listOf(RENT), 1),
                actual = listOf(before, told, engine.generated.size)
            )
        }

    @Test
    fun `the small model is not asked, and a failing one keeps nothing`() = runTest {
        engine.readiness = Outcome.Success(value = LlmModelInfo(isSmall = true))
        val small = looks.ask(look = look, kinds = kinds) {}
        engine.readiness = Outcome.Success(value = LlmModelInfo(isSmall = false))
        engine.failure = LlmError.NoModel
        val failed = looks.ask(look = look, kinds = kinds) {}

        assertEquals(
            expected = listOf<Any>(ModelLook.NO_MODEL, ModelLook.FAILED, true),
            actual = listOf(small, failed, looks.hasQuestions(look = look, kinds = kinds))
        )
    }

    private companion object {
        const val RENT = "Rent for [[Flat]] is 1200 euros a month."
    }
}
