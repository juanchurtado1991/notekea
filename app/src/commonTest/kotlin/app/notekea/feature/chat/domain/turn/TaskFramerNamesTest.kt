package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.frame.FrameCandidates
import app.notekea.feature.chat.domain.frame.FramePrompts
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.frame.TaskFramer
import app.notekea.feature.chat.domain.frame.candidate
import app.notekea.feature.chat.domain.frame.framed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class TaskFramerNamesTest {
    private val engine = FakeLlmEngine()

    private val framer = TaskFramer(engine, GhostModelJson())

    private suspend fun frameOf(
        task: String,
        candidates: List<FrameCandidates.Candidate>,
        replies: Map<String, String>
    ): TaskFrame? = framer.framed(engine, TurnTask(task), candidates, replies)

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

        assertEquals(listOf(baird.path, reid.path), frame?.openNotes)
    }
}
