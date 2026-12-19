package app.notekea.chat.domain.understand

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.skill.BuiltInSkills
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a request is routed: its kind of work, and whether it needs the web. */
class TurnRouterTest {
    private val engine = FakeLlmEngine()

    // Held-out 2, batch 20k: "ok ponle un total a la tabla" after two questions of the budget was routed with them as
    // one question, and answered; the change the newest message asks is the turn's work.
    @Test
    fun `a change the newest message asks is the work of a request that went on with questions`() =
        runTest {
            engine.reply = { messages ->
                val shown = messages.last().text

                when {
                    ReadingReply.ASKED in messages.first().text -> ReadingReply.of()
                    shown.contains("ok ponle") && "Said after" in shown -> ORGANIZE_WORK
                    else -> ASK
                }
            }

            val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())
            val on = PastedText.GOES_ON
            val asked = "cuanto llevo gastado este año?${on}y de viajes cuanto me queda"
            val total = "$asked${on}ok ponle un total a la tabla"

            val kinds = listOf(asked, total).map {
                router.route(task = it, skills = emptyList()).kind
            }

            assertEquals(
                expected = listOf(WorkKind.ASK, WorkKind.ORGANIZE),
                actual = kinds
            )
        }

    // Held-out case 10, the 12B at 3 bits: "a q hora abre el castillo de sintra?" was said to ask for the web, and
    // searched it unasked. The words that ask must be the request's own; none, or words it does not write, is no.
    @Test
    fun `a yes without the request's own words asking for the web leaves it to the notes`() =
        runTest {
            val replies = listOf(
                ReadingReply.of(),
                ReadingReply.of(web = "search the web")
            )

            val routed = replies.map { web ->
                engine.reply = { messages ->
                    if (ReadingReply.ASKED in messages.first().text) web else WEB_WORK
                }

                val task = "a q hora abre el castillo de sintra? voy en abril"

                TurnRouter(llmEngine = engine, modelJson = GhostModelJson())
                    .route(task = task, skills = emptyList())
                    .let {
                        it.kind to it.isWeb
                    }
            }

            assertEquals(
                expected = List(size = 2) {
                    WorkKind.ASK to false
                },
                actual = routed
            )
        }

    // The first batch's web 5 (2026-12-15): the model copied the offer's long question cut short, and the notes were
    // searched again. A private person's life is not looked up by the offer's words either.
    @Test
    fun `the web's offer taken is a search whatever the model copies, never of a private person`() =
        runTest {
            val routed = listOf("no", "yes").map { person ->
                engine.reply = { messages ->
                    val asked = messages.first().text

                    when {
                        ReadingReply.ASKED in asked -> ReadingReply.of()
                        "private person" in asked -> "{\"person\": \"$person\"}"
                        else -> ASK
                    }
                }

                val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                    task = WebAsked.offerOf(question = "¿cuánto cuesta el metro de encimera de cuarzo?"),
                    skills = emptyList()
                )

                route.kind to route.isWeb
            }

            assertEquals(
                expected = listOf(WorkKind.WEB to true, WorkKind.ASK to false),
                actual = routed
            )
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
                    ReadingReply.ASKED in asked -> ReadingReply.of()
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
                if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else WEB_WORK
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
            if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else CARDS_ORGANIZED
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
                if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else CHART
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

    // Held-out 12, the 12B at 4 bits (18q): "ok save that" with the whole overview under it was routed to ask.
    @Test
    fun `a long text given for a note is shown to the router by its start and its end`() = runTest {
        val given = List(size = 40) { "- Folder $it: notes about thing $it." }
            .plus(element = "Save it in Recipes.")
            .joinToString(separator = "\n")

        engine.reply = { ASK }

        TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            task = "ok save that\n\n$given",
            skills = emptyList()
        )

        val shown = engine
            .generated
            .first {
                "work, one of" in it.first().text
            }
            .last()
            .text

        assertEquals(
            expected = listOf(true, true, false, true),
            actual = listOf(
                shown.startsWith(prefix = "Request: ok save that"),
                shown.length < 700,
                "Folder 20" in shown,
                shown.endsWith(suffix = "Save it in Recipes.")
            )
        )
    }

    // Suite3 25 (2026-12-11): "resúmeme todas las notas de reuniones" was routed to write, and a note of the summary
    // proposed. A summary is answered in the chat; written when the request asks for a note or gives the text kept.
    @Test
    fun `a summary is answered unless the request asks for a note`() = runTest {
        engine.reply = { messages ->
            val system = messages.first().text
            val isOnlyRead = "resúmeme todas" in messages.last().text

            when {
                ReadingReply.ASKED !in system -> SUMMARY_WRITTEN
                isOnlyRead -> ReadingReply.of()
                else -> NOTE_READ
            }
        }

        val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

        val kinds = listOf(
            "resúmeme todas las notas de reuniones",
            "resume las reuniones en una nota",
            "make a summary note of my meetings",
            "resume las reuniones y guárdalo",
            "guárdalo\n\nLas reuniones: el kickoff fija el lanzamiento."
        ).map { router.route(task = it, skills = BuiltInSkills.all).kind }

        assertEquals(
            expected = listOf(WorkKind.ASK) + List(size = 4) { WorkKind.WRITE },
            actual = kinds
        )
    }

    // Practice web of 2026-12-17: "busca en internet…y agrégalo a la nota" routed to organize never reached the web.
    @Test
    fun `a change asked with a search of the web gets it, one that asks for none does not`() =
        runTest {
            engine.reply = { messages ->
                val system = messages.first().text

                when {
                    ReadingReply.ASKED in system && "Dune" in messages.last().text -> {
                        ReadingReply.of(AskedChange.ADD_TEXT, web = "busca en internet")
                    }

                    ReadingReply.ASKED in system -> {
                        ReadingReply.of(AskedChange.DELETE)
                    }

                    "private person" in system -> {
                        "{\"person\": \"no\"}"
                    }

                    else -> {
                        ORGANIZE_WORK
                    }
                }
            }

            val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

            val routed = listOf(
                "Busca en internet cuántas páginas tiene Dune y ponlo en su nota",
                "search duplicate recipes and delete them"
            ).map { task ->
                router.route(task = task, skills = emptyList()).let {
                    it.kind to it.isWeb
                }
            }

            assertEquals(
                expected = listOf(WorkKind.ORGANIZE to true, WorkKind.ORGANIZE to false),
                actual = routed
            )
        }

    // "garden plan in one line pls" (practice, 2026-12-18) wrote the note again as one line.
    @Test
    fun `an answer asked short is no note to write, one asked to be made short is`() = runTest {
        engine.reply = { messages ->
            val isOnlyShort = "garden plan in one line pls" in messages.last().text

            when {
                ReadingReply.ASKED !in messages.first().text -> "{\"work\": \"write\", \"skill\": \"none\"}"
                isOnlyShort -> ReadingReply.of(short = "in one line")
                else -> ReadingReply.of(AskedChange.EDIT_TEXT, short = "in one line")
            }
        }

        val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

        val kinds = listOf(
            "garden plan in one line pls",
            "rewrite the garden plan in one line",
            "new note on composting in three sentences",
            "incluye un resumen en dos frases al inicio del plan del jardín"
        ).map { router.route(task = it, skills = emptyList()).kind }

        assertEquals(
            expected = listOf(WorkKind.ASK, WorkKind.WRITE, WorkKind.WRITE, WorkKind.WRITE),
            actual = kinds
        )
    }

    private companion object {
        val NOTE_READ = ReadingReply.of(AskedChange.NEW_NOTE)
        const val CHART = "{\"work\":\"write\",\"skill\":\"flowchart\"}"
        const val SUMMARY_WRITTEN = "{\"work\":\"write\",\"skill\":\"document summary\"}"
        const val CARDS_ORGANIZED = "{\"work\":\"organize\",\"skill\":\"study cards\"}"
        const val ASK = "{\"work\": \"ask\", \"skill\": \"none\"}"
        const val WEB_WORK = "{\"work\": \"web\", \"skill\": \"none\"}"
        const val ORGANIZE_WORK = "{\"work\": \"organize\", \"skill\": \"none\"}"
        const val PERSON_YES = "{\"person\": \"yes\"}"
    }
}
