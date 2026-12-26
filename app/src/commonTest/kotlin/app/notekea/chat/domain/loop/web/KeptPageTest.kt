package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.MustRead
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeWordForms
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A page the request asks to keep as a note is clipped, not rewritten in the model's own lines. */
class KeptPageTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val fetched = mutableListOf<String>()
    private val bins = RelativePath("Farm/Grain/Bins.md")

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(emptyList()) },
                FetchTool(
                    { url ->
                        fetched += url
                        Outcome.Success("A bushel is a unit of volume.")
                    },
                    pagePassagesOf(engine)
                ),
                ReadTool(cache, FakeWordForms()),
                ChangeTools.clip,
                ChangeTools.append,
                ProposeTool(),
                AnswerTool()
            )
        )
    )

    // The frame of a turn whose model picked the Bins note as the one the task means.
    private val picked = TaskFrame(
        listOf(FrameTarget(bins)),
        FrameCount.ONE,
        listOf(bins),
        reason = FrameReason.PICK
    )

    // A web turn on [task], where the model clips the page and proposes: the tools its first call was offered, and
    // the moves made. With [frame], the vault holds the Bins note and the turn is framed so.
    private suspend fun run(task: String, frame: TaskFrame? = null): Pair<String, List<String>> {
        store.texts[bins] = "# Bins\n\nBin 2 holds 18,000 bushels."
        val before = engine.generated.size

        val turn = loopTurn(
            engine,
            cache,
            toolsets,
            frame?.let { framed ->
                FrameSource { _, _, _, _, _, _, _, _ -> framed }
            } ?: FrameSource.NONE
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            val isClipped = messages.any {
                "clip: added" in it.text
            }

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("web")
                }

                ReadingReply.ASKED in asked -> {
                    val isInto = "Add what" in messages.last().text

                    ReadingReply.webOf(
                        messages,
                        if (isInto) AskedChange.ADD_TEXT else AskedChange.NEW_NOTE
                    )
                }

                asked.startsWith("You say whether a request") -> {
                    """{"web":"yes"}"""
                }

                !asked.startsWith(LOOP_PROMPT) -> {
                    "Kept."
                }

                isClipped -> {
                    """{"tool":"propose","summary":"Kept."}"""
                }

                else -> {
                    """{"tool":"clip","url":"$PAGE"}"""
                }
            }
        }

        val notes = listOfNotNull(frame).map { entry(bins.value) }
        val named = notes.map { bins.bare() }

        val steps = turn(
            TurnTask(task),
            VAULT,
            notes,
            ActionContext("2026-12-02", notes = named),
            null
        ).toList()

        // This run's first call: the engine keeps every call of the test.
        val first = engine
            .generated
            .drop(n = before)
            .indexOfFirst { it.isLoopCall() }

        val moves = steps.filterIsInstance<AgentStep.Moving>().map { it.move }
        return engine.options[before + first].jsonSchema.orEmpty() to moves
    }

    @Test
    fun `a page asked to be kept as a note is not read ahead, and the first call is offered the clip alone`() =
        runTest {
            val (offered, moves) = run("Save $PAGE as a note in my Grain folder.")

            assertEquals(
                listOf(true, false, listOf("clip"), emptyList<String>()),
                listOf("clip" in offered, "append" in offered, moves, fetched)
            )
        }

    @Test
    fun `a page the person ticked under a request for a note is read ahead, with every tool offered`() = runTest {
        val (offered, moves) = run("research the bushel and write me a note\n\n$PAGE")

        assertEquals(
            listOf(true, listOf("fetch", "clip"), listOf(PAGE)),
            listOf("append" in offered, moves, fetched)
        )
    }

    // The web's runs of 2026-12-03: in 14 of 27 such requests the E2B's frame picked a note about the page's subject,
    // the loop read it with the page, and the model appended the page to it.
    @Test
    fun `a note the frame only picked is no note of the request, and one its words name is`() = runTest {
        val (kept, keptMoves) = run("Guarda en una nota la página $PAGE", picked)

        val (added, addedMoves) = run(
            "Add what $PAGE says to my bins note.",
            picked
        )

        assertEquals(
            listOf(false, listOf("clip"), true, listOf("fetch", "read", "clip")),
            listOf("append" in kept, keptMoves, "append" in added, addedMoves)
        )
    }

    // Its page read by nothing, the turn could end with neither the clip nor what the page says.
    @Test
    fun `a page whose clip is not made is read by the loop`() {
        val task = "Save $PAGE as a note in my Grain folder."
        val tools = toolsets.of(WorkKind.WEB, TurnTask(task), true).tools

        val state = RulesOfApp.stateOf(
            task,
            tools,
            kind = WorkKind.WEB,
            reading = Asked("", setOf(AskedChange.NEW_NOTE))
        )

        val first = MustRead.ahead(state)
        state.found += Found(ToolResult("clip: not added."), FoundOrigin.RESULT)

        assertEquals(
            listOf(emptyList(), listOf(ToolCall(FetchTool.NAME, mapOf(FetchTool.URL to PAGE)))),
            listOf(first, MustRead.ahead(state))
        )
    }

    private companion object {
        const val PAGE = "https://en.wikipedia.org/wiki/Bushel"
    }
}
