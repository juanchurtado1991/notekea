package app.notekea.cards.domain

import app.notekea.cards.data.GhostChoicesReader
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A card made a multiple choice question only when the model gives three good wrong answers (2026-11-13). */
class MakeChoicesUseCaseTest {
    private val engine = FakeLlmEngine()

    private val card = StudyCard(
        note = RelativePath(value = "Capitals.md"),
        line = 1,
        question = "Capital of Peru",
        answer = "Lima"
    )

    private val makeChoices = MakeChoicesUseCase(llmEngine = engine, reader = GhostChoicesReader())

    @Test
    fun `too few wrong answers, a reply that is not JSON, a failure or no model give no choices`() =
        runTest {
            val replies = listOf(
                "{\"wrong\":[\"Quito\",\"Quito.\",\"LIMA\"]}",
                "Quito, Bogotá, Caracas"
            ).map { reply ->
                engine.reply = { reply }
                makeChoices(card = card)
            }

            engine.failure = LlmError.EngineFailed
            val failed = makeChoices(card = card)

            engine.failure = null
            engine.readiness = Outcome.Failure(error = LlmError.NoModel)
            engine.generated.clear()
            val noModel = makeChoices(card = card)

            assertEquals(
                expected = listOf<Any?>(null, null, null, null, 0),
                actual = replies + failed + noModel + engine.generated.size
            )
        }

    // "más de 7 años" among three long phrases gave itself away (dogfood 2026-12-08).
    @Test
    fun `wrong answers shaped unlike the right one are asked for again, and kept only when alike`() =
        runTest {
            val years = card.copy(question = "Years of web experience", answer = "más de 7 años")

            val replies = ArrayDeque(
                elements = listOf(
                    "{\"wrong\":[\"casi una década de interfaces dinámicas\",\"más de 3 años\",\"un historial de " +
                        "cinco años en diseño UX\"]}",
                    "{\"wrong\":[\"más de 12 años\",\"menos de 2 años\",\"más de 3 años\"]}"
                )
            )

            engine.reply = { replies.removeFirst() }
            val choices = makeChoices(card = years)

            assertEquals(
                expected = setOf("más de 3 años", "más de 12 años", "menos de 2 años", "más de 7 años") to
                    2,
                actual = choices?.options?.toSet() to engine.generated.size
            )
        }
}
