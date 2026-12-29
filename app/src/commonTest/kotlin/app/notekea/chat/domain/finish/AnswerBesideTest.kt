package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.FakeReplyLines
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.guards.WhichOpen
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The answer to a question asked beside a change stands, with its figures nothing backs, whatever becomes of it. */
class AnswerBesideTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    private val open = TaskFrame(NOTES.map { FrameTarget(it) }, FrameCount.ONE, NOTES)

    private fun endOf(doubt: TaskFrame?) = TurnEnd(
        AgentFinalAnswer(engine),
        ProposalCheck(
            CheckPlanUseCase(),
            ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader())
        ),
        ProposalReview(engine, GhostModelJson()),
        replyLines = FakeReplyLines(),
        openOf = { _, _ -> doubt?.let { WhichOpen(it.choices, it.isCut) } }
    )

    // The turn's end on a note of frogs to write, when the notes hold nothing of them and [doubt] is open.
    private suspend fun stepOf(doubt: TaskFrame?): AgentStep {
        NOTES.forEach { store.texts[it] = "# Dune\n\nEin Buch von Frank Herbert." }

        engine.reply = { messages ->
            val isHeld = messages.first().text.startsWith("Say how much")
            if (isHeld) """{"holds":"nothing"}""" else AnswerPrompt.NOT_FOUND
        }

        val propose = ProposeTool(true)

        val state = RulesOfApp.stateOf(
            "Wie viele Seiten hat Dune? Und schreib eine Notiz über Frösche",
            listOf(propose),
            NOTES.map { entry(it.value) },
            doubt
        )

        state.turn.work.change(
            PlannedStep(
                ActionKind.WRITE_FROM_NOTES,
                mapOf(ActionField.TITLE to "Frösche", ActionField.TEXT to "was die Notizen über Frösche sagen"),
                listOf(NOTES.first().value)
            )
        )

        val call = ToolCall(propose.name, mapOf(ProposeTool.ANSWER to SAID, ProposeTool.SUMMARY to ""))
        return endOf(doubt).stepOf(call, propose, state, false) {}
    }

    @Test
    fun `it stands beside a note the notes hold nothing for, and the web is still offered`() = runTest {
        assertEquals(
            AgentStep.Finished("", isWebOffered = true, unbacked = listOf("470"), beside = SAID),
            stepOf(null)
        )
    }

    @Test
    fun `it stands beside the question of which note is meant`() = runTest {
        val step = stepOf(open) as AgentStep.Asked
        assertEquals(listOf(SAID, listOf("470"), 2), listOf(step.beside, step.unbacked, step.options.size))
    }

    private companion object {
        const val SAID = "Dune hat 470 Seiten."
        val NOTES = listOf(RelativePath("Bücher/Dune.md"), RelativePath("Filme/Dune.md"))
    }
}
