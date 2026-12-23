package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A page is cited by its number all along a turn, and the person only sees its link. */
class PageNumbersTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                FetchTool({ Outcome.Success(TEXT) }, pagePassagesOf(engine)),
                ChangeTools.append,
                ProposeTool(),
                AnswerTool()
            )
        )
    )

    // A web turn whose model makes [calls] in turn, and writes [answer] when one is asked of it.
    private suspend fun run(
        calls: List<String>,
        answer: String = "",
        change: AskedChange? = null
    ): List<AgentStep> {
        store.texts[RelativePath("Garden.md")] = "# Garden\n\nBeds by the wall."
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                ReadingReply.ASKED in asked && change != null -> ReadingReply.webOf(messages, change)
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(LOOP_PROMPT) -> left.removeFirst()
                asked.startsWith("Say how much") -> """{"holds":"all"}"""
                else -> answer
            }
        }

        return loopTurn(engine, cache, toolsets)(
            TurnTask("what does $PAGE say of basil? add it to Garden"),
            VAULT,
            listOf(entry("Garden.md")),
            ActionContext(
                "2026-12-22",
                notes = listOf("Garden"),
                history = listOf(ChatExchange("when to prune?", "In spring ([prune.example.org]($EARLIER))."))
            ),
            null
        ).toList()
    }

    @Test
    fun `a text added to a note has the links of the pages it numbers, read now or linked by the last answer`() =
        runTest {
            val steps = run(
                listOf(
                    """{"tool":"fetch","url":"$PAGE"}""",
                    """{"tool":"append","note":"Garden","text":"- Prune in spring [1]\n- Cut the blooms [2]"}""",
                    """{"tool":"propose","summary":"Added the care of basil [2]."}"""
                ),
                change = AskedChange.ADD_TEXT
            )

            val added = steps.filterIsInstance<AgentStep.Proposed>().flatMap { it.steps }.map { it.text }
            val first = engine.generated
                .first { it.isLoopCall() }
                .last()
                .text

            assertEquals(
                listOf(
                    listOf(
                        "- Prune in spring [prune.example.org]($EARLIER)\n- Cut the blooms [basil.example.org]($PAGE)"
                    ),
                    true
                ),
                listOf(added, "A: In spring ([1]).\nPages it links: [1] $EARLIER" in first)
            )
        }

    @Test
    fun `an answer is asked for with the pages by number, and shown with their links while it is written`() = runTest {
        val steps = run(
            listOf(
                """{"tool":"fetch","url":"$PAGE"}""",
                """{"tool":"answer","text":"Cut the blooms."}"""
            ),
            "Cut the blooms [2]."
        )

        val shown = "Cut the blooms [basil.example.org]($PAGE)."
        val written = steps.filterIsInstance<AgentStep.Writing>().map { it.answer }

        assertEquals(
            listOf(shown, shown, true),
            listOf(
                (steps.last() as? AgentStep.Finished)?.summary,
                written.last(),
                engine.generated.any { "\n\nPages read:\n[2] $PAGE" in it.last().text }
            )
        )
    }

    private companion object {
        const val PAGE = "https://basil.example.org/blooms"
        const val EARLIER = "https://prune.example.org/when"
        const val TEXT = "Basil: cut the blooms as soon as they show."
    }
}
