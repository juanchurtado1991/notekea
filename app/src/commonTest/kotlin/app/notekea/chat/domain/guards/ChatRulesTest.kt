package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.guards.TurnRule.Ban
import app.notekea.chat.domain.guards.TurnRule.Correction
import app.notekea.chat.domain.loop.OfferedTools
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeWordForms
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * No rule of the chat works against another: each contradiction once found in the app's list, by the turn that showed
 * it.
 */
class ChatRulesTest {
    private val read = ReadTool(NoteTextCache(FakeNoteContentStore()), FakeWordForms())
    private val fetch = FetchTool({ Outcome.Success("") }, pagePassagesOf())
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
        return rules.heldOf(call, state, tool)?.told
    }

    private fun correction(name: String, holds: Move, yields: Boolean, asks: Move?) = Correction(
        name,
        setOf(holds),
        asks = asks,
        yields = yields
    ) { _, _ -> Hold(name) }

    @Test
    fun `two rules of one name are refused before any turn`() {
        val asking = correction("ask which", Move.ANSWER, true, Move.ASK)
        assertFailsWith<IllegalArgumentException> { TurnRules(listOf(asking, asking)) }
    }

    @Test
    fun `what a rule asks for is not held back by another`() = runTest {
        val rules = TurnRules(
            listOf(
                correction("rarely ask", Move.ASK, true, null),
                correction("ask which", Move.ANSWER, true, Move.ASK)
            )
        )

        val state = RulesOfApp.stateOf(TASK, tools)
        val ask = ToolCall(AskUserTool.NAME)

        assertNotNull(told(answer, state, rules))
        assertNull(told(ask, state, rules))
    }

    // A note about the app that writes "ask_user" let the question after it through.
    @Test
    fun `a question is let through after a result that asks for it, not after one that writes its tool's name`() =
        runTest {
            val rules = TurnRules(listOf(correction("rarely ask", Move.ASK, true, null)))
            val ask = ToolCall(AskUserTool.NAME)

            val said = listOf(true, false).map { isAsking ->
                val state = RulesOfApp.stateOf(TASK, tools)
                state.found += Found(ToolResult("ask_user with them.", isAsking = isAsking), FoundOrigin.RESULT)
                told(ask, state, rules)
            }

            assertEquals(listOf(null, "rarely ask"), said)
        }

    @Test
    fun `nothing is asked for that a ban refused or no tool can do`() = runTest {
        val rules = TurnRules(
            listOf(
                Ban("never search", setOf(Move.SEARCH_WEB)) { _, _ -> Hold("never") },
                correction("search", Move.ANSWER, true, Move.SEARCH_WEB)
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
    fun `a turn asked for the web is offered its end once a search was made or refused`() = runTest {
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

        fun isEndOffered(): Boolean = OfferedTools.of(state, false)[AnswerTool.NAME] != null
        val before = isEndOffered()

        assertNotNull(told(searched, state))
        assertNull(told(answer, state))
        assertEquals(listOf(false, true), listOf(before, isEndOffered()))
    }

    // Two rules told it, each once: an answer that says why the note cannot be written was held twice.
    @Test
    fun `an answer to a request for a change is held once, whether it asks for a change or a note`() = runTest {
        val writing = listOf(AnswerTool(), ChangeTools.clip, ChangeTools.writeNote)

        val state = RulesOfApp.stateOf(
            "write a note about figs",
            writing,
            kind = WorkKind.WRITE,
            reading = Asked("", setOf(AskedChange.NEW_NOTE))
        )

        assertEquals(
            listOf(true, false),
            List(2) { told(answer, state) != null }
        )
    }

    // A question after the note was made was told that no change was made.
    @Test
    fun `a note asked before is owed until it is made or on the card that waits`() = runTest {
        val reading = Asked("", setOf(AskedChange.NEW_NOTE), newest = emptySet())
        val made = listOf(ActionStep(ActionKind.CREATE_NOTE))

        val held = listOf(reading, reading.after(made), reading.after(emptyList(), made)).map {
            val state = RulesOfApp.stateOf(
                "write a note about figs",
                listOf(AnswerTool(), fetch, ChangeTools.writeNote),
                kind = WorkKind.WEB,
                reading = it
            )

            told(answer, state) != null
        }

        assertEquals(listOf(true, false, false), held)
    }

    @Test
    fun `the notes on the topic of those read are told to be read, once`() = runTest {
        val plan = RelativePath("Care/Plan.md")
        val state = RulesOfApp.stateOf(TASK, tools, listOf(entry(plan.value)))
        state.turn.reads.add(RelativePath("People/Ana.md"))
        state.turn.reads.relate(listOf(plan))

        val holds = List(2) { RulesOfApp.rules.heldOf(answer, state, AnswerTool()) }

        assertEquals(
            listOf(true, null),
            holds.map { it?.told?.contains("you have not read it. Read before you answer") }
        )
    }

    private companion object {
        const val TASK = "what did Ana say?"
    }
}
