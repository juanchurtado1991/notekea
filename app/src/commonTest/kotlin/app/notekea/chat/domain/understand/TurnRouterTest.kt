package app.notekea.chat.domain.understand

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.skill.BuiltInSkills
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TaskPart
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a request is routed: its kind of work, and whether it needs the web. */
class TurnRouterTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `an answer typed keeps what was offered`() = runTest {
        val offered = listOf(Chosen(RelativePath("Home/Budget.md")))
        val reply = TaskPart.Answered("Which one?", "the first", listOf("Home/Budget"), offered = offered)
        val task = TurnRouter(engine, GhostModelJson()).answeredOf(TurnTask("tag the budget"), reply)
        assertEquals(listOf(reply), task.answersOn(offered))
    }

    // Held-out 2, batch 20k: "ok ponle un total a la tabla" after two questions of the budget was routed with them as
    // one question, and answered; the change the newest message asks is the turn's work.
    @Test
    fun `a change the newest message asks is the work of a request that went on with questions`() = runTest {
        engine.reply = { messages ->
            val shown = messages.last().text

            when {
                ReadingReply.ASKED in messages.first().text -> ReadingReply.of()
                shown.contains("ok ponle") && "Said after" in shown -> ORGANIZE_WORK
                else -> ASK
            }
        }

        val router = TurnRouter(engine, GhostModelJson())
        val asked = TurnTask("cuanto llevo gastado este año?").goingOn("y de viajes cuanto me queda")
        val total = asked.goingOn("ok ponle un total a la tabla")

        val kinds = listOf(asked, total).map {
            router.route(it, emptyList()).kind
        }

        assertEquals(
            listOf(WorkKind.ASK, WorkKind.ORGANIZE),
            kinds
        )
    }

    // The suite of 2026-12-27: "en español" after a long answer worked the whole question again, for over six minutes.
    @Test
    fun `the last answer asked again another way is talk, a change or more of the question is not`() = runTest {
        suspend fun kindOf(newest: String, last: String, vararg changes: AskedChange): WorkKind {
            engine.reply = { messages ->
                val shown = messages.last().text

                when {
                    ReadingReply.ASKED in messages.first().text && newest in shown -> ReadingReply.of(*changes)
                    ReadingReply.ASKED in messages.first().text -> ReadingReply.of()
                    "Said after" in shown -> RouteReply.of(last)
                    else -> ASK
                }
            }

            val task = TurnTask("welche Notizen habe ich über den Garten?").goingOn(newest)
            return TurnRouter(engine, GhostModelJson()).route(task, emptyList()).kind
        }

        assertEquals(
            listOf(WorkKind.TALK, WorkKind.ASK, WorkKind.ASK, WorkKind.WRITE),
            listOf(
                kindOf("plus court, s'il te plaît", "talk"),
                kindOf("auch im Ordner Haus", "ask"),
                kindOf("trag das in Haus ein", "talk", AskedChange.ADD_TEXT),
                kindOf("übersetz die Notiz Beete ins Spanische", "write", AskedChange.EDIT_TEXT)
            )
        )
    }

    // Held-out case 10, the 12B at 3 bits: "a q hora abre el castillo de sintra?" was said to ask for the web, and
    // searched it unasked. The words that ask must be the request's own; none, or words it does not write, is no.
    @Test
    fun `a yes without the request's own words asking for the web leaves it to the notes`() = runTest {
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
                .route(task = TurnTask(task), skills = emptyList())
                .let {
                    it.kind to it.isWeb
                }
        }

        assertEquals(
            List(2) {
                WorkKind.ASK to false
            },
            routed
        )
    }

    // The final review (2026-12-28): with no reading of whom it is about, the person's name went to the web.
    @Test
    fun `the web is closed when whether the request is of a private person cannot be read`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                "private person" in asked -> ""
                else -> ASK
            }
        }

        val route = TurnRouter(engine, GhostModelJson()).route(TurnTask("cherche Claire Petit en ligne"), emptyList())

        // Nor is the person told that a private one is not looked up.
        assertEquals(listOf(false, false), listOf(route.isWeb, route.isPrivate))
    }

    // The first batch's web 5 (2026-12-15): the model copied the offer's long question cut short, and the notes were
    // searched again. A private person's life is not looked up by the offer's words either.
    @Test
    fun `the web's offer taken is a search whatever the model copies, never of a private person`() = runTest {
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
                TurnTask("¿cuánto cuesta el metro de encimera de cuarzo?").searched(),
                emptyList()
            )

            route.kind to route.isWeb
        }

        assertEquals(
            listOf(WorkKind.WEB to true, WorkKind.ASK to false),
            routed
        )
    }

    // The code review of 2026-12-03: the person's question was asked only after the web's yes, and the web's work
    // keeps the web's tools after a no: "busca el teléfono de mi vecino Carlos" went out to the web.
    @Test
    fun `a request of the web's work about a private person is left to the notes, the web said no`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                "private person" in asked -> PERSON_YES
                ReadingReply.ASKED in asked -> ReadingReply.of()
                else -> WEB_WORK
            }
        }

        val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            TurnTask("Busca el teléfono de mi vecino Carlos"),
            emptyList()
        )

        assertEquals(
            WorkKind.ASK to false,
            route.kind to route.isWeb
        )
    }

    // The developer, 2026-12-07: "que es ghost serializer" searched the web though a note answers it. A request that
    // does not ask for the web in words is the notes' work, whatever work the model said.
    @Test
    fun `a request that does not ask for the web is looked up in the notes, even of the web's work`() = runTest {
        engine.reply = { messages ->
            if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else WEB_WORK
        }

        val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            TurnTask("que es ghost serializer"),
            emptyList()
        )

        assertEquals(
            WorkKind.ASK to false,
            route.kind to route.isWeb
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
            TurnTask("Haz tarjetas de estudio de la carpeta Biologia"),
            BuiltInSkills.all
        )

        assertEquals(WorkKind.WRITE, route.kind)
    }

    // The user suite of 2026-12-08: "mejora el gráfico" also wrote a note of the ideas it added to the chart.
    @Test
    fun `a chart's turn is given no tool that makes a new note, and keeps its chart and append`() = runTest {
        engine.reply = { messages ->
            if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else CHART
        }

        val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            TurnTask("mejora el gráfico: inventa tú una amenaza y una oportunidad más"),
            BuiltInSkills.all
        )

        val given = listOf("write_note", "create_note", "append", "make_chart").filterNot {
            it in route.withheld
        }

        assertEquals(
            listOf("append", "make_chart"),
            given
        )
    }

    // Held-out 12, the 12B at 4 bits (18q): "ok save that" with the whole overview under it was routed to ask.
    @Test
    fun `a long text given for a note is shown to the router by its start and its end`() = runTest {
        val given = List(size = 40) { "- Folder $it: notes about thing $it." }
            .plus(element = "Save it in Recipes.")
            .joinToString("\n")

        engine.reply = { ASK }

        TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            TurnTask("ok save that\n\n$given"),
            emptyList()
        )

        val shown = engine
            .generated
            .first {
                "work, one of" in it.first().text
            }.last()
            .text

        assertEquals(
            listOf(true, true, false, true),
            listOf(
                shown.startsWith("Request: ok save that"),
                shown.length < 700,
                "Folder 20" in shown,
                shown.endsWith("Save it in Recipes.")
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

        val router = TurnRouter(engine, GhostModelJson())

        val kinds = listOf(
            "resúmeme todas las notas de reuniones",
            "resume las reuniones en una nota",
            "make a summary note of my meetings",
            "resume las reuniones y guárdalo",
            "guárdalo\n\nLas reuniones: el kickoff fija el lanzamiento."
        ).map { router.route(TurnTask(it), BuiltInSkills.all).kind }

        assertEquals(
            listOf(WorkKind.ASK) + List(4) { WorkKind.WRITE },
            kinds
        )
    }

    // Practice web of 2026-12-17: "busca en internet…y agrégalo a la nota" routed to organize never reached the web.
    @Test
    fun `a change asked with a search of the web gets it, one that asks for none does not`() = runTest {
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

        val router = TurnRouter(engine, GhostModelJson())

        val routed = listOf(
            "Busca en internet cuántas páginas tiene Dune y ponlo en su nota",
            "search duplicate recipes and delete them"
        ).map { task ->
            router.route(task = TurnTask(task), skills = emptyList()).let {
                it.kind to it.isWeb
            }
        }

        assertEquals(
            listOf(WorkKind.ORGANIZE to true, WorkKind.ORGANIZE to false),
            routed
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

        val router = TurnRouter(engine, GhostModelJson())

        val kinds = listOf(
            "garden plan in one line pls",
            "rewrite the garden plan in one line",
            "new note on composting in three sentences",
            "incluye un resumen en dos frases al inicio del plan del jardín"
        ).map { router.route(TurnTask(it), emptyList()).kind }

        assertEquals(
            listOf(WorkKind.ASK, WorkKind.WRITE, WorkKind.WRITE, WorkKind.WRITE),
            kinds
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
