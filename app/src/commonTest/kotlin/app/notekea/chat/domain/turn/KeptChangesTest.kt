package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.FakeTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.app.ShowTools
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.HandTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change asked for is never dropped in silence by a later call or a later card. */
class KeptChangesTest {
    private val engine = FakeLlmEngine()
    private val sapiens = RelativePath("Books/Sapiens.md")

    private val runTurn = loopTurn(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        Toolsets(
            mapOf(
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.setProperty,
                    ChangeTools.append,
                    AnswerTool(),
                    ProposeTool(),
                    ShowTools.of { false }.first(),
                    HandTool.help,
                    UnopenedPage
                )
            )
        )
    )

    private suspend fun proposed(
        task: String,
        calls: List<String>,
        waiting: List<ActionStep> = emptyList()
    ): List<ActionStep> = card(task, calls, waiting).steps

    private suspend fun card(
        task: String,
        calls: List<String>,
        waiting: List<ActionStep> = emptyList()
    ): AgentStep.Proposed {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val prompt = messages.first().text

            when {
                ReadingReply.ASKED in prompt -> {
                    ReadingReply.of()
                }

                prompt.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("organize")
                }

                prompt.startsWith(LOOP_PROMPT) -> {
                    left.removeFirstOrNull() ?: PROPOSE
                }

                else -> {
                    "Done."
                }
            }
        }

        val last = runTurn(
            TurnTask(task),
            VAULT,
            listOf(entry(sapiens.value)),
            ActionContext(
                "2026-12-15",
                notes = listOf("Books/Sapiens"),
                waiting = waiting
            ),
            null
        ).toList()
            .last()

        return last as AgentStep.Proposed
    }

    // The first batch's web 6: three books appended, then two, then the three again, and the card had two. The shorter
    // list is held once, so it is called twice to take the place of the first.
    @Test
    fun `a change put back after another took its place is in the proposal again`() = runTest {
        val three = append("- [ ] Digital Minimalism\\n- [ ] Slow Productivity")
        val two = append("- [ ] Digital Minimalism")

        val steps = proposed(
            "add Digital Minimalism and Slow Productivity to Sapiens",
            listOf(three, two, two, three, PROPOSE)
        )

        assertEquals(
            listOf<String?>("- [ ] Digital Minimalism\n- [ ] Slow Productivity"),
            steps.map { it.text }
        )
    }

    // The review of 2026-12-15: one change alone, and two of one kind on one note; one worded otherwise is put right.
    @Test
    fun `the change alone on the waiting card, or one of two of a kind, is told of too`() = runTest {
        fun tasks(vararg texts: String) = texts.map { text ->
            ActionStep(ActionKind.APPEND_TEXT, listOf(sapiens), text = text)
        }

        suspend fun isTold(waiting: List<ActionStep>, call: String): Boolean {
            proposed(
                "add milk, bread and rating 4 to Sapiens",
                listOf(call, PROPOSE),
                waiting
            )

            return engine
                .generated
                .last { it.isLoopCall() }
                .last()
                .text
                .contains("the card this one replaces also holds")
        }

        assertEquals(
            listOf(true, true, false),
            listOf(
                isTold(
                    tasks("milk"),
                    set(RATING, "4")
                ),
                isTold(
                    tasks("milk", "bread"),
                    append("milk")
                ),
                isTold(tasks("milk"), append("whole milk"))
            )
        )
    }

    // Practice 13: the card replaced finished Sapiens and rated it 5; the one in its place had no rating.
    @Test
    fun `a card that replaces a waiting one is told once of the change it lacks`() = runTest {
        val waiting = listOf(FINISHED to "true", RATING to "5").map { (property, value) ->
            ActionStep(
                ActionKind.SET_PROPERTY,
                listOf(sapiens),
                property = property,
                value = value
            )
        }

        val finished = set(FINISHED, "true")
        val rated = set(RATING, "5")
        val task = "ponle rating 5 y finished true a Sapiens"

        val told = proposed(
            task,
            listOf(finished, PROPOSE, rated, PROPOSE),
            waiting
        )

        // Said once: proposed again without it, the person took it back.
        val takenBack = proposed(
            task,
            listOf(finished, PROPOSE, PROPOSE),
            waiting
        )

        assertEquals(
            listOf(listOf<String?>(FINISHED, RATING), listOf<String?>(FINISHED)),
            listOf(told, takenBack).map { steps ->
                steps.map { it.property }
            }
        )
    }

    // The review of 2026-12-19 (L3): a turn that ended on a note opened or on the app's guide dropped the changes it
    // had added, unsaid.
    @Test
    fun `a turn that ends on a note shown or on the guide ends on the card of its changes`() = runTest {
        val rated = set(RATING, "4")

        val ends = listOf(
            """{"tool":"open_note","note":"Books/Sapiens"}""",
            """{"tool":"help"}"""
        )

        assertEquals(
            listOf(listOf<String?>("4"), listOf("4")),
            ends.map { end ->
                proposed(
                    task = "set the rating of Sapiens to 4 and open it",
                    calls = listOf(rated, end)
                ).map { it.value }
            }
        )
    }

    @Test
    fun `a turn that lacks a browser for a page keeps the card of its changes, which says so`() = runTest {
        val card = card(
            task = "ponle rating 4 a Sapiens y lee su página",
            calls = listOf(set(RATING, "4"), """{"tool":"unopened"}""")
        )

        assertEquals(
            listOf<String?>("4") to listOf<ActionProblem>(ActionProblem.PageFailed(PageProblem.NO_BROWSER)),
            card.steps.map { it.value } to card.leftOut
        )
    }

    // Asks for a page that this computer has no browser to read.
    private object UnopenedPage : ChatTool by FakeTool("unopened", "reads a page") {
        override suspend fun run(call: ToolCall, context: ToolContext): ToolResult {
            context.web.unread("https://example.de/sapiens", PageProblem.NO_BROWSER)
            return ToolResult("could not be read")
        }
    }

    private fun append(text: String) = """{"tool":"append","note":"Books/Sapiens","text":"$text"}"""

    private fun set(property: String, value: String) =
        """{"tool":"set_property","notes":["Books/Sapiens"],"property":"$property","value":"$value"}"""

    private companion object {
        const val FINISHED = "finished"
        const val RATING = "rating"
        const val PROPOSE = """{"tool":"propose","summary":"The changes."}"""
    }
}
