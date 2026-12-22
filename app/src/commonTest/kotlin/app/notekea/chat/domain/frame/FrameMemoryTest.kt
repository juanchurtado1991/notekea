package app.notekea.chat.domain.frame

import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The note of a set the person's memory says the task's words mean, settled by the code (`docs/agent-memory.md`):
 * the loop's run of 2026-11-17 asked "which Laura?" with "Laura" is [[Laura Méndez]] in the memory.
 */
class FrameMemoryTest {
    private fun candidate(path: String) = FrameCandidates.Candidate(
        RelativePath(path),
        "",
        emptyList()
    )

    private fun line(text: String) = MemoryLine(
        MemorySection.PEOPLE,
        text,
        null
    )

    private val castro = candidate("People/Laura Castro.md")
    private val mendez = candidate("People/Laura Méndez.md")
    private val home = candidate("Home/Budget 2026.md")
    private val work = candidate("Work/Budget 2026.md")

    private val memory = listOf(
        line("\"Laura\" is [[Laura Méndez]]"),
        line("\"José\" is [[Laura Castro]]"),
        line("\"the budget\" and \"el presupuesto\" are [[Work/Budget 2026]]")
    )

    @Test
    fun `a line naming one note of the set settles it, by title or path, and none leaves it open`() {
        assertEquals(
            listOf(mendez, work, work, null, castro, null),
            listOf(
                FrameMemory.settledOf(
                    "what is Laura's phone number?",
                    listOf(castro, mendez),
                    memory
                ),
                FrameMemory.settledOf(
                    "what is the total of the budget?",
                    listOf(home, work),
                    memory
                ),
                FrameMemory.settledOf(
                    "¿cuánto suma el presupuesto 2026?",
                    listOf(home, work),
                    memory
                ),
                FrameMemory.settledOf(
                    "what is the total of the budgets?",
                    listOf(home, work),
                    memory
                ),
                FrameMemory.settledOf(
                    "José's email",
                    listOf(castro, mendez),
                    memory
                ),
                FrameMemory.settledOf(
                    "Joséfina's email",
                    listOf(castro, mendez),
                    memory
                )
            )
        )
    }

    // The code review of 2026-11-30: "Jose" never settled the José of the memory.
    @Test
    fun `the memory's words are matched with their accents folded`() {
        assertEquals(
            castro,
            FrameMemory.settledOf(
                "Jose's email",
                listOf(castro, mendez),
                memory
            )
        )
    }
}
