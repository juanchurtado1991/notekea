package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.TurnRule.Ban
import app.notekea.chat.domain.guards.TurnRule.Correction
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * No rule of the chat works against another (the developer, 2026-12-16). The app's list is checked whole, whatever is
 * added to it; then the contradictions found in it that day, each by the turn that showed it.
 */
class ChatRulesTest {
    private val read = ReadTool(NoteTextCache(FakeNoteContentStore()))
    private val search = WebSearchTool({ _, _ -> Outcome.Success(emptyList()) })
    private val tools = listOf(read, search, AnswerTool(), AskUserTool())

    private val answer = ToolCall(
        AnswerTool.NAME,
        mapOf(AnswerTool.TEXT to "Done.")
    )

    private suspend fun told(
        call: ToolCall,
        state: TurnState,
        rules: TurnRules = RulesOfApp.rules
    ): String? {
        val tool: ChatTool? = state.tools[call.name]
        return rules.heldOf(call, state, tool)
    }

    private fun correction(name: String, holds: Move, against: Against, asks: Move?) = Correction(
        name,
        setOf(holds),
        asks = asks,
        against = against
    ) { _, _ -> name }

    @Test
    fun `the rules of the app agree`() {
        assertEquals(
            emptyList(),
            RuleClash.of(RulesOfApp.rules.rules)
        )
    }

    @Test
    fun `rules that would work against each other are found before any turn`() {
        val asking = correction("ask which", Move.ANSWER, Against.YIELDS, Move.ASK)

        val clashes = listOf(
            // One asks for a question, the other never lets it through.
            listOf(asking, correction("never ask", Move.ASK, Against.COMES_FIRST, null)),
            // Each sends the model back to the other.
            listOf(
                correction("read first", Move.ASK, Against.COMES_FIRST, Move.READ_NOTE),
                correction("ask first", Move.READ_NOTE, Against.COMES_FIRST, Move.ASK)
            ),
            // Two of one name: the second would never be told.
            listOf(asking, asking),
            // One that gives way is no clash.
            listOf(asking, correction("rarely ask", Move.ASK, Against.YIELDS, null))
        )

        assertEquals(
            listOf(true, true, true, false),
            clashes.map { RuleClash.of(it).isNotEmpty() }
        )
    }

    @Test
    fun `what a rule asks for is not held back by another`() = runTest {
        val rules = TurnRules(
            listOf(
                correction("rarely ask", Move.ASK, Against.YIELDS, null),
                correction("ask which", Move.ANSWER, Against.YIELDS, Move.ASK)
            )
        )

        val state = RulesOfApp.stateOf(TASK, tools)
        val ask = ToolCall(AskUserTool.NAME)

        assertNotNull(told(answer, state, rules))
        assertNull(told(ask, state, rules))
    }

    @Test
    fun `nothing is asked for that a ban refused or no tool can do`() = runTest {
        val rules = TurnRules(
            listOf(
                Ban("never search", setOf(Move.SEARCH_WEB)) { _, _ -> "never" },
                correction("search", Move.ANSWER, Against.YIELDS, Move.SEARCH_WEB)
            )
        )

        val banned = RulesOfApp.stateOf(TASK, tools)
        told(ToolCall(WebSearchTool.NAME), banned, rules)

        // Three calls made again: the next may only end the turn.
        val ending = RulesOfApp.stateOf(TASK, tools)
        repeat(3) { ending.repeated += "read:a" }

        val states = listOf(
            banned,
            ending,
            RulesOfApp.stateOf(TASK, listOf(AnswerTool())),
            RulesOfApp.stateOf(TASK, tools)
        )

        assertEquals(
            listOf(null, null, null, "search"),
            states.map { told(answer, it, rules) }
        )
    }

    // "Not searched: a person's phone is never looked up on the web", and then "nothing was searched, search first".
    @Test
    fun `a search refused is not asked for again`() = runTest {
        val state = RulesOfApp.stateOf(
            "search the web for Laura Castro's phone number",
            tools,
            listOf(entry("People/Laura Castro.md")),
            isWeb = true,
            words = SaidWords(WordsQuestions.CONTACT to listOf("phone number"))
        )

        val searched = ToolCall(
            WebSearchTool.NAME,
            mapOf(WebSearchTool.QUERY to "Laura Castro phone number")
        )

        assertNotNull(told(searched, state))
        assertNull(told(answer, state))
    }

    // "Read Work/Budget too, it is about the same topic", and then "leave Work/Budget out of the answer".
    @Test
    fun `a namesake the answer leaves out is not asked to be read`() = runTest {
        val home = RelativePath("Home/Budget.md")
        val work = RelativePath("Work/Budget.md")

        val frame = TaskFrame(
            listOf(FrameTarget(home)),
            FrameCount.ONE,
            listOf(home, work),
            "my home budget",
            reason = FrameReason.WORDS
        )

        val state = RulesOfApp.stateOf(
            "what is in my home budget?",
            tools,
            listOf(home, work).map { entry(it.value) },
            frame
        )

        state.turn.reads.add(home)
        state.turn.reads.relate(listOf(work))

        assertNull(told(answer, state))
    }

    private companion object {
        const val TASK = "what did Ana say?"
    }
}
