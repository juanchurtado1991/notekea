package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A task about several notes that share a name means each of them. */
class SeveralSharedTest {
    private val goals = listOf("Personal/Goals 2027.md", "Work/Goals 2027.md").map {
        RelativePath(it)
    }

    // What the frame's model says the task means: both notes, or one of the two that both fit.
    private fun frameOf(count: FrameCount) = TaskFrame(
        goals.map { FrameTarget(it) },
        count,
        goals
    )

    private suspend fun resultOf(task: String, count: FrameCount): ToolResult = ChangeTools.addTag.run(
        ToolCall(
            ChangeTools.addTag.name,
            mapOf("notes" to "Personal/Goals 2027", "tag" to "2027")
        ),
        ToolContext(
            VAULT,
            listOf("Personal/Goals 2027.md", "Work/Goals 2027.md").map {
                entry(it)
            },
            TurnTask(task),
            null,
            frame = frameOf(count)
        )
    )

    private suspend fun said(task: String, count: FrameCount): String =
        resultOf(task, count).forModel.substringBefore(".")

    // Unmarked, the question the model was sent to ask would be held back as a needless one.
    @Test
    fun `a change held for the person to say which is marked as asking`() = runTest {
        assertEquals(
            listOf(true, false),
            listOf(
                resultOf("tag my Goals 2027 with 2027", FrameCount.ONE).isAsking,
                resultOf("tag both of my Goals 2027 notes with 2027", FrameCount.SEVERAL).isAsking
            )
        )
    }

    @Test
    fun `both notes of a shared name are each meant, and one of them alone is asked about`() = runTest {
        assertEquals(
            listOf("add_tag: added", "add_tag: not added yet"),
            listOf(
                said(
                    "tag both of my Goals 2027 notes with 2027",
                    FrameCount.SEVERAL
                ),
                said("tag my Goals 2027 with 2027", FrameCount.ONE)
            )
        )
    }
}
