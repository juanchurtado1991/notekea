package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.guards.TurnRule.Correction
import app.notekea.chat.domain.loop.OfferedTools
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteContentStore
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
    private val read = ReadTool(NoteTextCache(FakeNoteContentStore()))
    private val search = WebSearchTool({ _, _ -> Outcome.Success(emptyList()) })
    private val tools = listOf(read, search, AnswerTool(), AskUserTool())

    private val answer = ToolCall(
        AnswerTool.NAME,
        mapOf(AnswerTool.TEXT to "Done.")
    )

    private suspend fun told(call: ToolCall, state: TurnState): String? {
        val tool: ChatTool? = state.tools[call.name]
        return RulesOfApp.rules.heldOf(call, state, tool)?.told
    }

    @Test
    fun `two rules of one name are refused before any turn`() {
        val reading = Correction("read first", setOf(Move.ANSWER)) { _, _ -> null }
        assertFailsWith<IllegalArgumentException> { TurnRules(listOf(reading, reading)) }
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

    // A question after the note was made was told that no change was made.
    @Test
    fun `a note asked before is owed until it is made or on the card that waits`() {
        val reading = Asked("", setOf(AskedChange.NEW_NOTE), newest = emptySet())
        val made = listOf(ActionStep(ActionKind.CREATE_NOTE))

        val owed = listOf(reading, reading.after(made), reading.after(emptyList(), made)).map {
            val state = RulesOfApp.stateOf(
                "write a note about figs",
                listOf(AnswerTool(), ChangeTools.clip),
                kind = WorkKind.WEB,
                reading = it
            )

            NeedlessEnd.isUnmade(state)
        }

        assertEquals(listOf(true, false, false), owed)
    }

    @Test
    fun `an answer is not held for a note on the topic of those read, whose lines the read gave`() = runTest {
        val plan = RelativePath("Care/Plan.md")
        val state = RulesOfApp.stateOf(TASK, tools, listOf(entry(plan.value)))
        state.turn.reads.add(RelativePath("People/Ana.md"))
        state.turn.reads.relate(setOf(plan), "")

        assertNull(told(answer, state))
    }

    private companion object {
        const val TASK = "what did Ana say?"
    }
}
