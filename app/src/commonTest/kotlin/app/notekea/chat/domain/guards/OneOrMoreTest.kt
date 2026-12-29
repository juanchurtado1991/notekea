package app.notekea.chat.domain.guards

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A request of one note that the frame reads as every one: the person is asked which of those the turn changes. */
class OneOrMoreTest {
    private val engine = FakeLlmEngine()
    private val oneOrMore = OneOrMore(engine, GhostModelJson())
    private val marks = ChangeMarks(
        MarkQuestion(engine, GhostModelJson()),
        DailyNoteCheck(null),
        oneOrMore,
        FrameQuestions(engine, GhostModelJson())
    ) { _, _ -> emptyMap() }

    private fun said(number: String) {
        engine.reply = { """{"shown":"notatet","number":"$number"}""" }
    }

    // What is offered at the end of a turn of [steps], and how many times the model was asked.
    private suspend fun endOf(
        vararg steps: PlannedStep,
        count: FrameCount = FrameCount.EVERY,
        task: TurnTask = TASK
    ): Pair<Map<String, Chosen>, Int> {
        engine.generated.clear()
        val frame = TaskFrame(emptyList(), count, emptyList(), WORDS)
        val state = RulesOfApp.stateOf(task.said, listOf(ProposeTool()), NOTES.map { entry(it) }, frame, task = task)
        steps.forEach { state.turn.work.change(it) }
        return marks.of(state, emptyList())?.choices.orEmpty() to engine.generated.size
    }

    @Test
    fun `one note said and several changed asks which of them, whatever the change`() = runTest {
        said("one")

        val changes = listOf(
            listOf(PlannedStep(ActionKind.TRASH, notes = BOTH)),
            listOf(PlannedStep(ActionKind.SET_PROPERTY, mapOf(ActionField.PROPERTY to "by"), BOTH)),
            BOTH.map { PlannedStep(ActionKind.APPEND_TEXT, mapOf(ActionField.NOTE to it, ActionField.TEXT to "ok")) },
            listOf(PlannedStep(ActionKind.MAKE_CARDS, mapOf(ActionField.FOLDER to "Rejser")))
        )

        val which = BOTH.associateWith { Chosen(RelativePath("$it.md")) }
        assertEquals(List(changes.size) { which to 1 }, changes.map { endOf(*it.toTypedArray()) })
    }

    @Test
    fun `a request whose number is not told, or whose reply cannot be read, asks too, and more do not`() = runTest {
        val trash = PlannedStep(ActionKind.TRASH, notes = BOTH)

        val asked = listOf("unclear", "more", "").map { number ->
            said(number)
            endOf(trash).first.size
        }

        assertEquals(listOf(2, 0, 2), asked)

        assertEquals(
            listOf(OneOrMore.INSTRUCTIONS, "Request: ${TASK.said}\n\nWhat it is about: $WORDS"),
            engine.generated.single().map { it.text }
        )
    }

    @Test
    fun `nothing is asked of the model of one note changed, of notes read, of those named or of an answer`() = runTest {
        said("one")
        val trash = PlannedStep(ActionKind.TRASH, notes = BOTH)

        val ends = listOf(
            endOf(PlannedStep(ActionKind.TRASH, notes = BOTH.take(1))),
            endOf(PlannedStep(ActionKind.WRITE_FROM_NOTES, mapOf(ActionField.TITLE to "Alt"), BOTH)),
            endOf(trash, count = FrameCount.SEVERAL),
            endOf(trash, task = TASK.answered("Hvilken?", "begge to", BOTH, offered = OFFERED))
        )

        assertEquals(List(ends.size) { emptyMap<String, Chosen>() to 0 }, ends)
    }

    private companion object {
        val TASK = TurnTask("slet notatet i mappen Rejser")
        const val WORDS = "notatet i mappen Rejser"
        val BOTH = listOf("Rejser/Aarhus", "Rejser/Skagen")
        val OFFERED = BOTH.map { Chosen(RelativePath("$it.md")) }
        val NOTES = BOTH.map { "$it.md" } + "Hjem/Have.md"
    }
}
