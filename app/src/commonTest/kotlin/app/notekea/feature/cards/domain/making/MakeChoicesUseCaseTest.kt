package app.notekea.feature.cards.domain.making

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.feature.cards.data.GhostChoicesReader
import app.notekea.feature.cards.domain.study.StudyCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MakeChoicesUseCaseTest {
    private val engine = FakeLlmEngine()

    private val card = StudyCard(
        RelativePath("Capitals.md"),
        1,
        "Capital of Peru",
        "Lima"
    )

    private val makeChoices = MakeChoicesUseCase(engine, GhostChoicesReader())

    @Test
    fun `too few wrong answers, a reply that is not JSON, a failure or no model give no choices`() = runTest {
        val replies = listOf("{\"wrong\":[\"Quito\",\"Quito.\",\"LIMA\"]}", "Quito, Bogotá, Caracas").map { reply ->
            engine.reply = { reply }
            makeChoices(card)
        }

        engine.failure = LlmError.EngineFailed
        val failed = makeChoices(card)

        engine.failure = null
        engine.readiness = Outcome.Failure(LlmError.NoModel)
        engine.generated.clear()
        val noModel = makeChoices(card)

        assertEquals(listOf<Any?>(null, null, null, null, 0), replies + failed + noModel + engine.generated.size)
    }

    @Test
    fun `wrong answers shaped unlike the right one are asked for again, and kept only when alike`() = runTest {
        val years = card.copy(question = "Years of web experience", answer = "más de 7 años")

        val replies = ArrayDeque(
            listOf(
                "{\"wrong\":[\"casi una década de interfaces dinámicas\",\"más de 3 años\",\"un historial de " +
                    "cinco años en diseño UX\"]}",
                "{\"wrong\":[\"más de 12 años\",\"menos de 2 años\",\"más de 3 años\"]}"
            )
        )

        engine.reply = { replies.removeFirst() }
        val choices = makeChoices(years)

        assertEquals(
            setOf("más de 3 años", "más de 12 años", "menos de 2 años", "más de 7 años") to
                2,
            choices?.options?.toSet() to engine.generated.size
        )
    }
}
