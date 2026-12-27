package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.ModelWordsReader
import app.notekea.chat.domain.skill.Skill
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.FakeSourceSites
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.understand.TurnRoute
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * How a turn starts: the router's schema with a skill named with a quote, the vault's own web sources trusted, the
 * country a search is made in, and a turn that writes framed as a change.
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
            TurnTask("write a note about soil"),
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
        engine.reply = { RouteReply.of("ask") }

        val router = TurnRouter(engine, GhostModelJson())

        assertEquals(
            WorkKind.ASK,
            router
                .route(TurnTask("find the phone of Laura I saved in a note"), emptyList())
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
                val routed = RouteReply.of(work)
                if (isWorkAsked) routed else """{"web":"$web","changes":[],"person":"no"}"""
            }

            router.route(TurnTask("research compost"), emptyList()).isWeb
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
                val routed = RouteReply.of(work)
                if (isWorkAsked) routed else """{"web":"yes","person":"yes"}"""
            }

            val route = router.route(
                TurnTask("find my neighbour's home address"),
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
    fun `the vault's own web sources are trusted`() = runTest {
        val start = TurnStart(
            engine,
            GhostModelJson(),
            Toolsets(emptyMap()),
            VaultGuide(NoteTextCache(FakeNoteContentStore())),
            FrameSource.NONE,
            null,
            FakeSourceSites(sites = listOf("fao.org")),
            null
        )

        val trusts = mutableListOf<SourceTrust.Trust>()

        flow<AgentStep> {
            val state = with(start) {
                started(
                    TurnTask("how do I water tomatoes?"),
                    VAULT,
                    emptyList(),
                    ActionContext("2026-11-14"),
                    TurnRoute(WorkKind.ASK, null),
                    emptyList(),
                    ModelWordsReader(engine, GhostModelJson()),
                    null,
                    null,
                    null
                )
            }

            trusts += listOf("www.fao.org", "x.com").map { state.turn.trust.of(it) }
        }.collect()

        assertEquals(
            listOf(SourceTrust.Trust.TRUSTED, SourceTrust.Trust.NEW),
            trusts
        )
    }

    // The web's exams of 2026-12-02: a retired teacher "from Bristol, England" who lives in Lisbon.
    @Test
    fun `where the person lives is what Settings wrote alone, else every line about them`() {
        val about = listOf("Soy de Lima.", "I live in Campo de Ourique, Lisbon, Portugal, since March 2025.")
            .map { MemoryLine(MemorySection.ABOUT, it, null) }

        val teacher = MemoryLine(MemorySection.ABOUT, "Soy maestra.", null)
        val other = MemoryLine(MemorySection.SOURCES, "fao.org is reliable", null)

        assertEquals(
            listOf(about.last().text, "Soy de Lima.\nSoy maestra.", ""),
            listOf(about + other, listOf(about.first(), teacher, other), listOf(other)).map { TurnSetup.homeOf(it) }
        )
    }

    @Test
    fun `a turn that writes is framed as a change, as one that organizes, and a question is not`() = runTest {
        val asked = mutableListOf<Boolean>()

        val frames = FrameSource { _, _, _, _, isChange, _, _, _ ->
            asked += isChange
            null
        }

        listOf(WorkKind.WRITE, WorkKind.ORGANIZE, WorkKind.ASK).forEach { kind ->
            TurnSetup.frameOf(
                TurnTask("add a misc line of 200 to the budget"),
                VAULT,
                emptyList(),
                emptyList(),
                kind,
                frames = frames,
                context = ActionContext("2026-11-14"),
                openNote = null,
                isScoped = false
            )
        }

        assertEquals(
            listOf(true, true, false),
            asked
        )
    }
}
