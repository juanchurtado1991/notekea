package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.finish.AgentFinalAnswer
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameReason
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MemoryAgainstTaskTest {
    private val engine = FakeLlmEngine()

    private val home = RelativePath("Home/Budget 2026.md")
    private val work = RelativePath("Work/Budget 2026.md")

    private val budget = MemoryLine(
        MemorySection.PEOPLE,
        "\"the budget\" is [[Work/Budget 2026]]",
        null
    )

    private fun given(meant: RelativePath) = TurnSetup.memoryOf(
        listOf(budget),
        TaskFrame(
            listOf(FrameTarget(meant)),
            FrameCount.ONE,
            listOf(home, work)
        )
    )

    @Test
    fun `a memory line naming a note the frame says the task does not mean is not given to the loop`() {
        assertEquals(listOf(emptyList(), listOf(budget)), listOf(given(home), given(work)))
    }

    @Test
    fun `a line is said to be used when its name settled the note, never when it was only given`() {
        fun used(task: String, meant: RelativePath, reason: FrameReason) = TurnSetup.usedOf(
            task,
            listOf(budget),
            TaskFrame(listOf(FrameTarget(meant)), FrameCount.ONE, listOf(home, work), reason = reason)
        )

        assertEquals(
            listOf(listOf(budget), listOf(budget), emptyList(), emptyList(), emptyList()),
            listOf(
                used("add 40 to my budget", work, FrameReason.MEMORY),
                used("add 40 to the budget", work, FrameReason.PICK),
                used("add 40 to the work expenses", work, FrameReason.PICK),
                used("add 40 to the work budget", work, FrameReason.NAMES),
                used("add 40 to the budget", home, FrameReason.PICK)
            )
        )
    }

    @Test
    fun `no line is said to be used when no one note is meant`() {
        val open = TaskFrame(listOf(FrameTarget(home), FrameTarget(work)), FrameCount.ONE, listOf(home, work))

        assertEquals(
            List(2) { emptyList<MemoryLine>() },
            listOf(null, open).map { TurnSetup.usedOf("add 40 to the budget", listOf(budget), it) }
        )
    }

    @Test
    fun `the answer is written knowing what the memory says`() = runTest {
        engine.reply = { "Her phone is **8855-2310**." }

        AgentFinalAnswer(llmEngine = engine, GhostModelJson()).written(
            TurnTask("what is my sister's phone?"),
            foundOf("read \"Rosa Quesada\":\nphone: 8855-2310"),
            "",
            listOf("\"my sister\" is [[Rosa Quesada]]"),
            {}
        )

        val asked = engine.generated.last().joinToString("\n") { it.text }

        assertEquals(true, "- \"my sister\" is [[Rosa Quesada]]" in asked)
    }
}
