package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.frame.framed
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names a task writes, short ones too, which tell one note of a set from another. */
class TaskFramerNamesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(engine, GhostModelJson())

    // Each question's reply, by the prompt that asks it.
    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>
    ): TaskFrame? = framer.framed(engine, TurnTask(task), candidates, replies)

    // The code review of 2026-12-01: a name of three letters the task writes made no set of the notes it names, and
    // the one Tom picked was settled of two.
    @Test
    fun `a note picked that a name of three letters names is open with the others it names`() = runTest {
        val baird = candidate("People/Tom Baird.md")
        val reid = candidate("People/Tom Reid.md")

        val frame = frameOf(
            "add to Tom's note that he came to office hours today",
            listOf(baird, reid),
            mapOf(
                FramePrompts.COUNT to """{"count":"one","words":"office hours","thing":"new"}""",
                FramePrompts.PICK to """{"pick":"N1"}"""
            )
        )

        assertEquals(
            listOf(baird.path, reid.path),
            frame?.openNotes
        )
    }
}
