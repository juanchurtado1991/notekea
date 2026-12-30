package app.notekea.feature.chat.domain.understand

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.skill.BuiltInSkills
import app.notekea.feature.chat.domain.turn.Chosen
import app.notekea.feature.chat.domain.turn.ReadingReply
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TaskPart
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class TurnRouterTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `an answer typed keeps what was offered`() = runTest {
        val offered = listOf(Chosen(RelativePath("Home/Budget.md")))
        val reply = TaskPart.Answered("Which one?", "the first", listOf("Home/Budget"), offered = offered)
        val task = TurnRouter(engine, GhostModelJson()).answeredOf(TurnTask("tag the budget"), reply)
        assertEquals(listOf(reply), task.answersOn(offered))
    }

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

        assertEquals(listOf(WorkKind.ASK, WorkKind.ORGANIZE), kinds)
    }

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

    @Test
    fun `a yes without the request's own words asking for the web leaves it to the notes`() = runTest {
        val replies = listOf(ReadingReply.of(), ReadingReply.of(web = "search the web"))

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

        assertEquals(listOf(false, false), listOf(route.isWeb, route.isPrivate))
    }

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

        assertEquals(listOf(WorkKind.WEB to true, WorkKind.ASK to false), routed)
    }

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

        assertEquals(WorkKind.ASK to false, route.kind to route.isWeb)
    }

    @Test
    fun `a request that does not ask for the web is looked up in the notes, even of the web's work`() = runTest {
        engine.reply = { messages ->
            if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else WEB_WORK
        }

        val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
            TurnTask("que es ghost serializer"),
            emptyList()
        )

        assertEquals(WorkKind.ASK to false, route.kind to route.isWeb)
    }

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

        assertEquals(listOf("append", "make_chart"), given)
    }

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

        assertEquals(listOf(WorkKind.ASK) + List(4) { WorkKind.WRITE }, kinds)
    }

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

        assertEquals(listOf(WorkKind.ORGANIZE to true, WorkKind.ORGANIZE to false), routed)
    }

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

        assertEquals(listOf(WorkKind.ASK, WorkKind.WRITE, WorkKind.WRITE, WorkKind.WRITE), kinds)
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
