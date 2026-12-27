package app.notekea.chat.domain.turn

import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The memory against the task's own words; which note the task means is the frame's. */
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

    // The frame, not a word list, says which note "the household budget" means: the memory's line about the other
    // one is not given, so it cannot pull the turn back to it. When the frame says the remembered one, it is given.
    @Test
    fun `a memory line naming a note the frame says the task does not mean is not given to the loop`() {
        assertEquals(
            listOf(emptyList(), listOf(budget)),
            listOf(given(home), given(work))
        )
    }

    // Every line is given now: a step for each said the turn had used what it only had.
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

        AgentFinalAnswer(llmEngine = engine).written(
            TurnTask("what is my sister's phone?"),
            foundOf("read \"Rosa Quesada\":\nphone: 8855-2310"),
            "",
            listOf("\"my sister\" is [[Rosa Quesada]]"),
            {}
        )

        // The answer's call, the last: the question of whether what was found answers comes first.
        val asked = engine.generated.last().joinToString("\n") { it.text }

        assertEquals(
            true,
            "- \"my sister\" is [[Rosa Quesada]]" in asked
        )
    }
}
