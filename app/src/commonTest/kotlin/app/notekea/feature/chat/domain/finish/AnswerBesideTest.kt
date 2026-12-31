package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.guards.RulesOfApp
import app.notekea.feature.chat.domain.guards.WhichOpen
import app.notekea.feature.chat.domain.language.FakeReplyLines
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AnswerBesideTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    private val open = TaskFrame(NOTES.map { FrameTarget(it) }, FrameCount.ONE, NOTES)

    private fun endOf(doubt: TaskFrame?) = TurnEnd(
        AgentFinalAnswer(engine, GhostModelJson()),
        ProposalCheck(
            CheckPlanUseCase(),
            ComposeNotesUseCase(engine, NoteTextCache(store), GhostTextNotesReader(), GhostModelJson())
        ),
        ProposalReview(engine, GhostModelJson()),
        replyLines = FakeReplyLines(),
        openOf = { _, _ -> doubt?.let { WhichOpen(it.choices, it.isCut) } }
    )

    private suspend fun stepOf(doubt: TaskFrame?, again: String? = null): AgentStep {
        NOTES.forEach { store.texts[it] = "# Dune\n\nEin Buch von Frank Herbert." }

        engine.reply = { messages ->
            val held = if (again == null) "nothing" else "all"
            val isHeld = messages.first().text.startsWith("Say how much")
            if (isHeld) """{"holds":"$held"}""" else again ?: AnswerPrompt.NOT_FOUND
        }

        val propose = ProposeTool(true)

        val state = RulesOfApp.stateOf(
            "Wie viele Seiten hat Dune? Und schreib eine Notiz über Frösche",
            listOf(propose),
            NOTES.map { entry(it.value) },
            doubt
        )

        if (again != null) state.found += Found(ToolResult(SUM, worked = SUM), FoundOrigin.RESULT)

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
        assertEquals(AgentStep.Finished("", isWebOffered = true, unbacked = listOf("470"), beside = SAID), stepOf(null))
    }

    @Test
    fun `it stands beside the question of which note is meant`() = runTest {
        val step = stepOf(open) as AgentStep.Asked
        assertEquals(listOf(SAID, listOf("470"), 2), listOf(step.beside, step.unbacked, step.options.size))
    }

    @Test
    fun `one written again with no room left says it was cut`() = runTest {
        engine.cutsReplies = true
        val step = stepOf(open, "Ana bringt die Stühle. ".repeat(300)) as AgentStep.Asked

        assertEquals(listOf(true, true), listOf(step.isCut, step.beside.endsWith("Stühle.")))
    }

    @Test
    fun `it names the notes it is from that were read in part, whatever it stands beside, and a card alone does not`() =
        runTest {
            val state = RulesOfApp.stateOf("Wie viele Seiten hat Dune?", emptyList())
            state.turn.reads.add(NOTES.first(), "Ein Buch.")
            state.turn.reads.add(RelativePath("Frösche.md"), "Grün.")
            val beside =
                AnswerBeside(EndAnswer(AgentFinalAnswer(engine, GhostModelJson()), WebOffer({ false }, { null })))

            val told = listOf(SAID, "").map { said ->
                listOf(
                    AgentStep.Proposed(emptyList(), said),
                    AgentStep.Asked("Which one?", emptyList()),
                    AgentStep.Finished("", readInPart = listOf("Frösche")),
                    AgentStep.Stopped(null)
                ).map { readInPartOf(beside.on(it, beside.of(state, said) {}, state)) }
            }

            assertEquals(
                listOf(
                    listOf(listOf("Dune"), listOf("Dune"), listOf("Frösche", "Dune"), listOf("Dune")),
                    listOf(emptyList(), emptyList(), listOf("Frösche"), emptyList())
                ),
                told
            )
        }

    private fun readInPartOf(step: AgentStep): List<String>? = when (step) {
        is AgentStep.Proposed -> step.readInPart
        is AgentStep.Asked -> step.readInPart
        is AgentStep.Finished -> step.readInPart
        is AgentStep.Stopped -> step.readInPart
        else -> null
    }

    private companion object {
        const val SUM = "400 + 12 = 412"
        const val SAID = "Dune hat 470 Seiten."
        val NOTES = listOf(RelativePath("Bücher/Dune.md"), RelativePath("Filme/Dune.md"))
    }
}
