package app.notekea.chat.domain.loop

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.route.TurnRouter
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.skill.Skill
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.web.domain.SourceTrust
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
    fun `a skill named with a quote and a backslash is escaped in the schema, and its name fits the reply`() =
        runTest {
            // Longer than the router's reply was given room for: the reply was cut and read as no route.
            val long = " of writing a note".repeat(n = 20)
            val name = "Sam's \"best\" way\\$long"
            val written = "\"Sam's \\\"best\\\" way\\\\$long\""

            engine.reply = { "{\"work\":\"write\",\"skill\":$written}" }

            val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

            val route = router.route(
                task = "write a note about soil",
                skills = listOf(
                    Skill(name = name, description = "A way.", instructions = "")
                )
            )

            val options = engine.options.first()

            assertEquals(
                expected = listOf(true, true, name),
                actual = listOf(
                    written in options.jsonSchema.orEmpty(),
                    options.maxTokens > engine.countTokens(text = written),
                    route.skill?.name
                )
            )
        }

    @Test
    fun `the work the router chose stands, whatever words the request uses`() = runTest {
        engine.reply = { """{"work":"ask","skill":"none"}""" }

        val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

        assertEquals(
            expected = WorkKind.ASK,
            actual = router
                .route(task = "find the phone of Laura I saved in a note", skills = emptyList())
                .kind
        )
    }

    // Asked beside the work, the E2B took a yes for the web's work: the web is a question of its own (2026-12-01).
    @Test
    fun `whether a request needs the web is asked apart from its work, and only of a work that can use it`() =
        runTest {
            val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

            val routes = listOf(
                "write" to "yes",
                "ask" to "yes",
                "web" to "no",
                "organize" to "yes",
                "app" to "yes"
            ).map { (work, web) ->
                engine.reply = { messages ->
                    val isWorkAsked = "work, one of" in messages.first().text
                    val routed = """{"work":"$work","skill":"none"}"""

                    if (isWorkAsked) {
                        routed
                    } else {
                        """{"words":"research","web":"$web","person":"no"}"""
                    }
                }

                router.route(task = "research compost", skills = emptyList()).isWeb
            }

            // The work's schema has no web field: "web" is one of its works only.
            val isAskedTogether = engine.options.any {
                val schema = it.jsonSchema.orEmpty()
                "\"work\"" in schema && "\"web\":{" in schema
            }

            // Organizing can use it since 2026-12-17: "busca en internet… y agrégalo a la nota" is often routed there.
            // Nine calls and six more: a request that asks for the web is asked whether it is about a person, and what
            // it asks written; the
            // web's work the web was not asked for goes to the notes (2026-12-07).
            assertEquals(
                expected = listOf(listOf(true, true, false, true, false), false, 15),
                actual = listOf(routes, isAskedTogether, engine.options.size)
            )
        }

    // The web's runs of 2026-12-03: told to search, the 12B looked up eight neighbours, clients and students.
    @Test
    fun `a request about a private person never gets the web, and the web's work becomes the notes'`() =
        runTest {
            val router = TurnRouter(llmEngine = engine, modelJson = GhostModelJson())

            val routes = listOf("web", "ask", "write").map { work ->
                engine.reply = { messages ->
                    val isWorkAsked = "work, one of" in messages.first().text
                    val routed = """{"work":"$work","skill":"none"}"""
                    if (isWorkAsked) routed else """{"web":"yes","person":"yes"}"""
                }

                val route = router.route(
                    task = "find my neighbour's home address",
                    skills = emptyList()
                )

                listOf(route.kind, route.isWeb)
            }

            assertEquals(
                expected = listOf(
                    listOf(WorkKind.ASK, false),
                    listOf(WorkKind.ASK, false),
                    listOf(WorkKind.WRITE, false)
                ),
                actual = routes
            )
        }

    @Test
    fun `the vault's own web sources are trusted`() {
        val turn = TurnSetup.contextOf(
            task = "how is compost made?",
            vaultPath = VAULT,
            notes = emptyList(),
            today = "2026-11-17",
            remembered = emptyList(),
            openNote = null,
            sources = listOf("fao.org")
        )

        assertEquals(
            expected = SourceTrust.Trust.TRUSTED,
            actual = turn.trust.of(domain = "www.fao.org")
        )
    }

    // The web's exams of 2026-12-02: a retired teacher "from Bristol, England" who lives in Lisbon.
    @Test
    fun `the country is the task's, else where the memory says the person lives, before one it names in passing`() {
        val remembered = listOf(
            "I am a retired teacher from Bristol, England, aged 68.",
            "I live in Campo de Ourique, Lisbon, Portugal, since March 2025."
        ).map { MemoryLine(section = MemorySection.ABOUT, text = it, origin = null) }

        val tasks = listOf("where can I buy a kettle?", "where can I buy a kettle in Spain?")

        val countries = tasks.map { task ->
            TurnSetup
                .contextOf(
                    task = task,
                    vaultPath = VAULT,
                    notes = emptyList(),
                    today = "2026-12-03",
                    remembered = remembered,
                    openNote = null
                )
                .country
        }

        assertEquals(
            expected = listOf("PT", "ES"),
            actual = countries
        )
    }

    @Test
    fun `a turn that writes is framed as a change, as one that organizes, and a question is not`() =
        runTest {
            val asked = mutableListOf<Boolean>()

            val frames = FrameSource { _, _, _, _, isChange, _, _ ->
                asked += isChange
                null
            }

            listOf(WorkKind.WRITE, WorkKind.ORGANIZE, WorkKind.ASK).forEach { kind ->
                TurnSetup.frameOf(
                    task = "add a misc line of 200 to the budget",
                    vaultPath = VAULT,
                    notes = emptyList(),
                    memory = emptyList(),
                    kind = kind,
                    frames = frames,
                    context = ActionContext(today = "2026-11-14"),
                    openNote = null
                )
            }

            assertEquals(
                expected = listOf(true, true, false),
                actual = asked
            )
        }
}
