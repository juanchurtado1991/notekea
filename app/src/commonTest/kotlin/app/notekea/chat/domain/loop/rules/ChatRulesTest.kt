package app.notekea.chat.domain.loop.rules

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameReason
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.rules.TurnRule.Ban
import app.notekea.chat.domain.loop.rules.TurnRule.Correction
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.AskUserTool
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
    private val read =
        ReadTool(noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()))
    private val search = WebSearchTool(provider = { _, _ -> Outcome.Success(value = emptyList()) })
    private val tools = listOf(read, search, AnswerTool(), AskUserTool())

    private val answer = ToolCall(
        name = AnswerTool.NAME,
        arguments = mapOf(AnswerTool.TEXT to "Done.")
    )

    private suspend fun told(
        call: ToolCall,
        state: TurnState,
        rules: TurnRules = RulesOfApp.rules
    ): String? {
        val tool: ChatTool? = state.tools[call.name]
        return rules.heldOf(call = call, state = state, tool = tool)
    }

    private fun correction(name: String, holds: Move, against: Against, asks: Move?) = Correction(
        name = name,
        holds = setOf(holds),
        asks = asks,
        against = against
    ) { _, _ -> name }

    @Test
    fun `the rules of the app agree`() {
        assertEquals(
            expected = emptyList(),
            actual = RuleClash.of(rules = RulesOfApp.rules.rules)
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
            expected = listOf(true, true, true, false),
            actual = clashes.map { RuleClash.of(rules = it).isNotEmpty() }
        )
    }

    @Test
    fun `what a rule asks for is not held back by another`() = runTest {
        val rules = TurnRules(
            rules = listOf(
                correction("rarely ask", Move.ASK, Against.YIELDS, null),
                correction("ask which", Move.ANSWER, Against.YIELDS, Move.ASK)
            )
        )

        val state = RulesOfApp.stateOf(task = TASK, tools = tools)
        val ask = ToolCall(name = AskUserTool.NAME)

        assertNotNull(actual = told(call = answer, state = state, rules = rules))
        assertNull(actual = told(call = ask, state = state, rules = rules))
    }

    @Test
    fun `nothing is asked for that a ban refused or no tool can do`() = runTest {
        val rules = TurnRules(
            rules = listOf(
                Ban(name = "never search", holds = setOf(Move.SEARCH_WEB)) { _, _ -> "never" },
                correction("search", Move.ANSWER, Against.YIELDS, Move.SEARCH_WEB)
            )
        )

        val banned = RulesOfApp.stateOf(task = TASK, tools = tools)
        told(call = ToolCall(name = WebSearchTool.NAME), state = banned, rules = rules)

        // Three calls made again: the next may only end the turn.
        val ending = RulesOfApp.stateOf(task = TASK, tools = tools)
        repeat(times = 3) { ending.repeated += "read:a" }

        val states = listOf(
            banned,
            ending,
            RulesOfApp.stateOf(task = TASK, tools = listOf(AnswerTool())),
            RulesOfApp.stateOf(task = TASK, tools = tools)
        )

        assertEquals(
            expected = listOf(null, null, null, "search"),
            actual = states.map { told(call = answer, state = it, rules = rules) }
        )
    }

    // "Not searched: a person's phone is never looked up on the web", and then "nothing was searched, search first".
    @Test
    fun `a search refused is not asked for again`() = runTest {
        val state = RulesOfApp.stateOf(
            task = "search the web for Laura Castro's phone number",
            tools = tools,
            notes = listOf(entry(path = "People/Laura Castro.md")),
            isWeb = true,
            words = SaidWords(WordsQuestions.CONTACT to listOf("phone number"))
        )

        val searched = ToolCall(
            name = WebSearchTool.NAME,
            arguments = mapOf(WebSearchTool.QUERY to "Laura Castro phone number")
        )

        assertNotNull(actual = told(call = searched, state = state))
        assertNull(actual = told(call = answer, state = state))
    }

    // "Read Work/Budget too, it is about the same topic", and then "leave Work/Budget out of the answer".
    @Test
    fun `a namesake the answer leaves out is not asked to be read`() = runTest {
        val home = RelativePath(value = "Home/Budget.md")
        val work = RelativePath(value = "Work/Budget.md")

        val frame = TaskFrame(
            targets = listOf(FrameTarget(note = home)),
            count = FrameCount.ONE,
            candidates = listOf(home, work),
            words = "my home budget",
            reason = FrameReason.WORDS
        )

        val state = RulesOfApp.stateOf(
            task = "what is in my home budget?",
            tools = tools,
            notes = listOf(home, work).map { entry(path = it.value) },
            frame = frame
        )

        state.turn.reads.add(note = home)
        state.turn.reads.relate(notes = listOf(work))

        assertNull(actual = told(call = answer, state = state))
    }

    private companion object {
        const val TASK = "what did Ana say?"
    }
}
