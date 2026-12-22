package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * How a turn starts (the bug hunt of 2026-11-17): the router's schema with a skill named with a quote (E12), the
 * vault's own web sources trusted (E7), and a turn that writes framed as a change (the frame alone, 2026-11-18).
 */
class TurnStartTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `a skill named with a quote and a backslash is escaped in the schema, and its name fits the reply`() = runTest {
        // Longer than the router's reply was given room for: the reply was cut and read as no route.
        val long = " of writing a note".repeat(20)
        val name = "Sam's \"best\" way\\$long"
        val written = "\"Sam's \\\"best\\\" way\\\\$long\""

        engine.reply = { "{\"work\":\"write\",\"skill\":$written}" }

        val router = TurnRouter(engine, GhostModelJson())

        val route = router.route(
            "write a note about soil",
            listOf(
                Skill(name, "A way.", "")
            )
        )

        val options = engine.options.first {
            "\"work\"" in it.jsonSchema.orEmpty()
        }

        assertEquals(
            listOf(true, true, name),
            listOf(
                written in options.jsonSchema.orEmpty(),
                options.maxTokens > engine.countTokens(written),
                route.skill?.name
            )
        )
    }

    @Test
    fun `the work the router chose stands, whatever words the request uses`() = runTest {
        engine.reply = { """{"work":"ask","skill":"none"}""" }

        val router = TurnRouter(engine, GhostModelJson())

        assertEquals(
            WorkKind.ASK,
            router
                .route("find the phone of Laura I saved in a note", emptyList())
                .kind
        )
    }

    // Asked beside the work, the E2B took a yes for the web's work: the web is a question of its own (2026-12-01).
    @Test
    fun `whether a request needs the web is asked apart from its work, and only of a work that can use it`() = runTest {
        val router = TurnRouter(engine, GhostModelJson())

        val routes = listOf(
            "write" to "research",
            "ask" to "research",
            "web" to "",
            "organize" to "research",
            "app" to "research"
        ).map { (work, web) ->
            engine.reply = { messages ->
                val isWorkAsked = "work, one of" in messages.first().text
                val routed = """{"work":"$work","skill":"none"}"""
                if (isWorkAsked) routed else """{"web":"$web","changes":[],"person":"no"}"""
            }

            router.route("research compost", emptyList()).isWeb
        }

        // The work's schema has no web field: "web" is one of its works only.
        val isAskedTogether = engine.options.any {
            val schema = it.jsonSchema.orEmpty()
            "\"work\"" in schema && "\"web\":{" in schema
        }

        // Organizing can use it since 2026-12-17: "busca en internet… y agrégalo a la nota" is often routed there.
        // Two calls each, the reading and the work, and whether it is about a person for the three that ask for
        // the web; the web's work the web was not asked for goes to the notes (2026-12-07).
        assertEquals(
            listOf(listOf(true, true, false, true, false), false, 13),
            listOf(routes, isAskedTogether, engine.options.size)
        )
    }

    // The web's runs of 2026-12-03: told to search, the 12B looked up eight neighbours, clients and students.
    @Test
    fun `a request about a private person never gets the web, and the web's work becomes the notes'`() = runTest {
        val router = TurnRouter(engine, GhostModelJson())

        val routes = listOf("web", "ask", "write").map { work ->
            engine.reply = { messages ->
                val isWorkAsked = "work, one of" in messages.first().text
                val routed = """{"work":"$work","skill":"none"}"""
                if (isWorkAsked) routed else """{"web":"yes","person":"yes"}"""
            }

            val route = router.route(
                "find my neighbour's home address",
                emptyList()
            )

            listOf(route.kind, route.isWeb)
        }

        assertEquals(
            listOf(
                listOf(WorkKind.ASK, false),
                listOf(WorkKind.ASK, false),
                listOf(WorkKind.WRITE, false)
            ),
            routes
        )
    }

    @Test
    fun `the vault's own web sources are trusted`() {
        val turn = TurnSetup.contextOf(
            "how is compost made?",
            VAULT,
            emptyList(),
            "2026-11-17",
            emptyList(),
            null,
            sources = listOf("fao.org")
        )

        assertEquals(
            SourceTrust.Trust.TRUSTED,
            turn.trust.of("www.fao.org")
        )
    }

    // The web's exams of 2026-12-02: a retired teacher "from Bristol, England" who lives in Lisbon.
    @Test
    fun `the country is the task's, else where the memory says the person lives, before one it names in passing`() {
        val remembered = listOf(
            "I am a retired teacher from Bristol, England, aged 68.",
            "I live in Campo de Ourique, Lisbon, Portugal, since March 2025."
        ).map { MemoryLine(MemorySection.ABOUT, it, null) }

        val tasks = listOf("where can I buy a kettle?", "where can I buy a kettle in Spain?")

        val countries = tasks.map { task ->
            TurnSetup
                .contextOf(
                    task,
                    VAULT,
                    emptyList(),
                    "2026-12-03",
                    remembered,
                    null
                ).country
        }

        assertEquals(
            listOf("PT", "ES"),
            countries
        )
    }

    @Test
    fun `a turn that writes is framed as a change, as one that organizes, and a question is not`() = runTest {
        val asked = mutableListOf<Boolean>()

        val frames = FrameSource { _, _, _, _, isChange, _, _ ->
            asked += isChange
            null
        }

        listOf(WorkKind.WRITE, WorkKind.ORGANIZE, WorkKind.ASK).forEach { kind ->
            TurnSetup.frameOf(
                "add a misc line of 200 to the budget",
                VAULT,
                emptyList(),
                emptyList(),
                kind,
                frames = frames,
                context = ActionContext("2026-11-14"),
                openNote = null
            )
        }

        assertEquals(
            listOf(true, true, false),
            asked
        )
    }
}
