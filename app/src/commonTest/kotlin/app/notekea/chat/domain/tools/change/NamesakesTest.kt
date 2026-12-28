package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which of several notes of one name a request means is proved by what the person said, never by the model's pick. */
class NamesakesTest {
    private val home = RelativePath("Home/Budget.md")
    private val work = RelativePath("Work/Budget.md")
    private val options = listOf("Home/Budget", "Work/Budget")

    private fun contextOf(
        task: TurnTask,
        frame: TaskFrame? = null,
        openNote: RelativePath? = null,
        lastNotes: List<String> = emptyList(),
        remembered: List<MemoryLine> = emptyList()
    ) = ToolContext(
        VAULT,
        listOf(entry(home.value), entry(work.value)),
        task,
        openNote,
        frame = frame,
        lastNotes = lastNotes,
        remembered = remembered
    )

    private fun meantIn(context: ToolContext): List<RelativePath> = Namesakes.meantOf(listOf(home, work), context)

    private fun frameOf(count: FrameCount, isGuessed: Boolean, notes: List<RelativePath>) =
        TaskFrame(notes.map { FrameTarget(it, isGuessed = isGuessed) }, count, listOf(home, work))

    @Test
    fun `nothing said means none of them, the model's own pick and one of several picked neither`() {
        val task = TurnTask("mets Budget à jour")

        assertEquals(
            List(3) { emptyList() },
            listOf(
                contextOf(task),
                contextOf(task, frameOf(FrameCount.ONE, true, listOf(home))),
                contextOf(task, frameOf(FrameCount.SEVERAL, false, listOf(home)))
            ).map(::meantIn)
        )
    }

    @Test
    fun `the words, the frame, a choice, the memory and the note the chat is on each mean one`() {
        val task = TurnTask("mets Budget à jour")
        val line = MemoryLine(MemorySection.PEOPLE, "\"la caisse\" is [[Work/Budget]]", null)

        assertEquals(
            List(7) { listOf(work) },
            listOf(
                contextOf(TurnTask("mets le budget de Work à jour")),
                contextOf(task, frameOf(FrameCount.ONE, false, listOf(work))),
                contextOf(task.answered("Lequel ?", options.last(), options, Chosen(work))),
                contextOf(task.answered("Laquelle ?", "Loyer 900", chosen = Chosen(work, FrameEntry("- Loyer 900")))),
                contextOf(TurnTask("mets la caisse à jour"), remembered = listOf(line)),
                contextOf(task, lastNotes = listOf("Work/Budget")),
                contextOf(task, openNote = work)
            ).map(::meantIn)
        )
    }

    @Test
    fun `both are meant when the request is of both or of every one, or the person answered in words`() {
        val task = TurnTask("mets Budget à jour")

        assertEquals(
            List(3) { listOf(home, work) },
            listOf(
                contextOf(task, frameOf(FrameCount.SEVERAL, false, listOf(home, work))),
                contextOf(task, frameOf(FrameCount.EVERY, false, emptyList())),
                contextOf(task.answered("Lequel ?", "les deux", options))
            ).map(::meantIn)
        )
    }

    // Two of three named apart: each is said.
    @Test
    fun `each of several the words tell apart is meant, and the one left is not`() {
        val lab = RelativePath("Lab/Budget.md")

        val context = ToolContext(
            VAULT,
            listOf(home, work, lab).map { entry(it.value) },
            TurnTask("tag the home budget and the lab budget as paid"),
            null
        )

        assertEquals(listOf(home, lab), Namesakes.meantOf(listOf(home, work, lab), context))
    }
}
