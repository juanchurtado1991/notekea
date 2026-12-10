package app.notekea.chat.domain.loop.route

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.skill.BuiltInSkills
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a request is routed: its kind of work, and whether it needs the web. */
class TurnRouterTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `the web question's reply is read whole, written a field a line as the model writes it`() =
        runTest {
            // Spaces and line breaks are tokens too: one a character, at worst.
            engine.cutsReplies = true
            engine.tokensOf = { it.length }

            engine.reply = { messages ->
                if ("asks to use the web" in messages.first().text) WEB_YES else ASK
            }

            val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                task = "¿En qué estadio se jugó la final de la Eurocopa 2024?",
                skills = emptyList()
            )

            assertTrue(actual = route.isWeb)
        }

    // The code review of 2026-12-03: the person's question was asked only after the web's yes, and the web's work
    // keeps the web's tools after a no: "busca el teléfono de mi vecino Carlos" went out to the web.
    @Test
    fun `a request of the web's work about a private person is left to the notes, the web said no`() =
        runTest {
            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    "private person" in asked -> PERSON_YES
                    "asks to use the web" in asked -> WEB_NO
                    else -> WEB_WORK
                }
            }

            val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                task = "Busca el teléfono de mi vecino Carlos",
                skills = emptyList()
            )

            assertEquals(
                expected = WorkKind.ASK to false,
                actual = route.kind to route.isWeb
            )
        }

    // The developer, 2026-12-07: "que es ghost serializer" searched the web though a note answers it. A request that
    // does not ask for the web in words is the notes' work, whatever work the model said.
    @Test
    fun `a request that does not ask for the web is looked up in the notes, even of the web's work`() =
        runTest {
            engine.reply = { messages ->
                if ("asks to use the web" in messages.first().text) WEB_NO else WEB_WORK
            }

            val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                task = "que es ghost serializer",
                skills = emptyList()
            )

            assertEquals(
                expected = WorkKind.ASK to false,
                actual = route.kind to route.isWeb
            )
        }

    // The Mac's probe of PR B: "haz tarjetas de estudio de la carpeta Biologia" went to organize, which has no
    // make_cards, and the E4B wrote a note of cards instead.
    @Test
    fun `a skill that needs one work's tools gets that work`() = runTest {
        engine.reply = { messages ->
            if ("asks to use the web" in messages.first().text) WEB_NO else CARDS_ORGANIZED
        }

        val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            task = "Haz tarjetas de estudio de la carpeta Biologia",
            skills = BuiltInSkills.all
        )

        assertEquals(expected = WorkKind.WRITE, actual = route.kind)
    }

    // The user suite of 2026-12-08: "mejora el gráfico" also wrote a note of the ideas it added to the chart.
    @Test
    fun `a chart's turn is given no tool that makes a new note, and keeps its chart and append`() =
        runTest {
            engine.reply = { messages ->
                if ("asks to use the web" in messages.first().text) WEB_NO else CHART
            }

            val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                task = "mejora el gráfico: inventa tú una amenaza y una oportunidad más",
                skills = BuiltInSkills.all
            )

            val given = listOf("write_note", "create_note", "append", "make_chart").filterNot {
                it in route.withheld
            }

            assertEquals(
                expected = listOf("append", "make_chart"),
                actual = given
            )
        }

    // The held-out suite of 2026-12-09: "ponle la etiqueta urgente", after a question about the launch, was routed
    // as the question it went on with, ask, and tagged nothing. The message is the request; the earlier one, what it is
    // about.
    @Test
    fun `a message that goes on with an earlier request is routed as the message asks`() = runTest {
        engine.reply = { messages ->
            val request = messages.last().text.substringAfterLast(delimiter = "Request: ")

            when {
                "asks to use the web" in messages.first().text -> WEB_NO
                request == "ponle la etiqueta urgente" -> ORGANIZE
                else -> ASK
            }
        }

        val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            task = "quien lleva el lanzamiento?${PastedText.GOES_ON}ponle la etiqueta urgente",
            skills = emptyList()
        )

        assertEquals(expected = WorkKind.ORGANIZE, actual = route.kind)
    }

    private companion object {
        const val ORGANIZE = "{\"work\": \"organize\", \"skill\": \"none\"}"
        const val CHART = "{\"work\":\"write\",\"skill\":\"flowchart\"}"
        const val CARDS_ORGANIZED = "{\"work\":\"organize\",\"skill\":\"study cards\"}"
        const val WEB_YES = "{\n  \"web\": \"yes\"\n}"
        const val ASK = "{\"work\": \"ask\", \"skill\": \"none\"}"
        const val WEB_WORK = "{\"work\": \"web\", \"skill\": \"none\"}"
        const val WEB_NO = "{\"web\": \"no\"}"
        const val PERSON_YES = "{\"person\": \"yes\"}"
    }
}
