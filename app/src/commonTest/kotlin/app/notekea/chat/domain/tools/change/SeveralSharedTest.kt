package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A task about several notes that share a name means each of them (the run after the bug hunt, 2026-11-17): told to
 * ask which, the 4B asked "which Goals 2027?" for "tag both of my Goals 2027 notes".
 */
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

    private suspend fun said(task: String, count: FrameCount): String = ChangeTools
        .addTag
        .run(
            call = ToolCall(
                ChangeTools.addTag.name,
                mapOf(
                    "notes" to "Personal/Goals 2027",
                    "tag" to "2027"
                )
            ),
            context = ToolContext(
                VAULT,
                listOf("Personal/Goals 2027.md", "Work/Goals 2027.md").map {
                    entry(it)
                },
                task,
                null,
                frame = frameOf(count)
            )
        ).forModel
        .substringBefore(".")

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
