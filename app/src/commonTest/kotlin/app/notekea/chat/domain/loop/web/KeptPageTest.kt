package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.WebAskedReply
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameReason
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A page the request asks to keep as a note. The web exams of 2026-12-02: the E4B clipped 15 of 27 such requests and
 * all 15 were right; where the page was read first, it wrote lines of its own, and 4 of 12 were.
 */
class KeptPageTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val fetched = mutableListOf<String>()
    private val bins = RelativePath(value = "Farm/Grain/Bins.md")

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(value = emptyList()) },
                FetchTool(
                    pageReader = { url ->
                        fetched += url
                        Outcome.Success(value = "A bushel is a unit of volume.")
                    },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                ReadTool(noteTextCache = cache),
                ChangeTools.clip,
                ChangeTools.append,
                ProposeTool(),
                AnswerTool()
            )
        )
    )

    // The frame of a turn whose model picked the Bins note as the one the task means.
    private val picked = TaskFrame(
        targets = listOf(FrameTarget(note = bins)),
        count = FrameCount.ONE,
        candidates = listOf(bins),
        reason = FrameReason.PICK
    )

    // A web turn on [task], where the model clips the page and proposes: the tools its first call was offered, and
    // the moves made. With [frame], the vault holds the Bins note and the turn is framed so.
    private suspend fun run(task: String, frame: TaskFrame? = null): Pair<String, List<String>> {
        store.texts[bins] = "# Bins\n\nBin 2 holds 18,000 bushels."
        val before = engine.generated.size

        val turn = loopTurn(
            engine = engine,
            cache = cache,
            toolsets = toolsets,
            frames = frame?.let { framed ->
                FrameSource { _, _, _, _, _, _, _ -> framed }
            }
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            val isClipped = messages.any {
                "clip: added" in it.text
            }

            when {
                asked.startsWith(prefix = "You say how a request") -> {
                    """{"work":"web","skill":"none"}"""
                }

                "asks to use the web" in asked -> {
                    WebAskedReply.yesOf(messages = messages)
                }

                "to be written in the person's notes" in asked -> {
                    if ("Add what" in messages.last().text) {
                        """{"writes":"into"}"""
                    } else {
                        """{"writes":"new"}"""
                    }
                }

                asked.startsWith(prefix = "You say whether a request") -> {
                    """{"web":"yes"}"""
                }

                !asked.startsWith(prefix = CALLS) -> {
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

        val notes = listOfNotNull(frame).map { entry(path = bins.value) }
        val named = notes.map { bins.bare() }

        val steps = turn(
            task = task,
            vaultPath = VAULT,
            notes = notes,
            context = ActionContext(today = "2026-12-02", notes = named),
            openNote = null
        ).toList()

        // This run's first call: the engine keeps every call of the test.
        val first = engine
            .generated
            .drop(n = before)
            .indexOfFirst(::isCall)

        val moves = steps.filterIsInstance<AgentStep.Moving>().map { it.move }
        return engine.options[before + first].jsonSchema.orEmpty() to moves
    }

    private fun isCall(messages: List<ChatMessage>): Boolean =
        messages.first().text.startsWith(prefix = CALLS)

    @Test
    fun `a page asked to be kept as a note is not read ahead, and the first call is offered the clip alone`() =
        runTest {
            val (offered, moves) = run(task = "Save $PAGE as a note in my Grain folder.")

            assertEquals(
                expected = listOf(true, false, listOf("clip"), emptyList<String>()),
                actual = listOf("clip" in offered, "append" in offered, moves, fetched)
            )
        }

    @Test
    fun `a page the person ticked under a request for a note is read ahead, with every tool offered`() =
        runTest {
            val (offered, moves) = run(task = "research the bushel and write me a note\n\n$PAGE")

            assertEquals(
                expected = listOf(true, listOf("fetch", "clip"), listOf(PAGE)),
                actual = listOf("append" in offered, moves, fetched)
            )
        }

    // The web's runs of 2026-12-03: in 14 of 27 such requests the E2B's frame picked a note about the page's subject,
    // the loop read it with the page, and the model appended the page to it.
    @Test
    fun `a note the frame only picked is no note of the request, and one its words name is`() =
        runTest {
            val (kept, keptMoves) = run(task = "Guarda en una nota la página $PAGE", frame = picked)

            val (added, addedMoves) = run(
                task = "Add what $PAGE says to my bins note.",
                frame = picked
            )

            assertEquals(
                expected = listOf(false, listOf("clip"), true, listOf("fetch", "read", "clip")),
                actual = listOf("append" in kept, keptMoves, "append" in added, addedMoves)
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val PAGE = "https://en.wikipedia.org/wiki/Bushel"
    }
}
