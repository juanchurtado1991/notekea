package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SeveralSharedTest {
    private val goals = listOf("Personal/Goals 2027.md", "Work/Goals 2027.md").map {
        RelativePath(it)
    }

    private fun frameOf(count: FrameCount) = TaskFrame(
        goals.map { FrameTarget(it) },
        count,
        goals
    )

    private suspend fun said(task: String, count: FrameCount): String = ChangeTools.addTag
        .run(
            ToolCall(ChangeTools.addTag.name, mapOf("notes" to "Personal/Goals 2027", "tag" to "2027")),
            ToolContext(
                VAULT,
                listOf("Personal/Goals 2027.md", "Work/Goals 2027.md").map {
                    entry(it)
                },
                TurnTask(task),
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
                said("tag both of my Goals 2027 notes with 2027", FrameCount.SEVERAL),
                said("tag my Goals 2027 with 2027", FrameCount.ONE)
            )
        )
    }
}
