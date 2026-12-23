package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.loopTasks
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A request written in two lines is worked on whole, its second line no text of the note it asks for. */
class RequestLinesTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        Toolsets(
            mapOf(
                WorkKind.WRITE to listOf(ChangeTools.createNote, ProposeTool(), AnswerTool()),
                WorkKind.ASK to listOf(AnswerTool())
            )
        )
    )

    // Whether the loop is given the request in one line, when it asks for [change].
    private suspend fun isJoined(change: AskedChange): Boolean {
        engine.generated.clear()

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("write")
                ReadingReply.ASKED in asked -> ReadingReply.of(change)
                asked == WordsQuestions.DICTATED.system -> """{"text":""}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"$SAID"}"""
                else -> SAID
            }
        }

        runTurn(
            TurnTask("create a note Trip\nwith a table of prices"),
            VAULT,
            listOf(entry("Home.md")),
            ActionContext("2026-11-17", notes = listOf("Home")),
            null
        ).toList()

        return "create a note Trip with a table of prices" in engine.loopTasks().first()
    }

    @Test
    fun `a new note's request in two lines is one, and any other is as it was written`() = runTest {
        assertEquals(
            listOf(true, false),
            listOf(isJoined(AskedChange.NEW_NOTE), isJoined(AskedChange.ADD_TEXT))
        )
    }

    private companion object {
        const val SAID = "I could not write it."
    }
}
