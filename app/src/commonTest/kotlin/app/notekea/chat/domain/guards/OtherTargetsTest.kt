package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameReason
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The last look before a change to one thing is proposed: what else the request could be about is found beside the line
 * and the note to change, marked, and asked of the person.
 */
class OtherTargetsTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val plants = RelativePath("Home/Plants.md")
    private val garden = RelativePath("Garden/Plants.md")

    private val settled = TaskFrame(
        listOf(FrameTarget(plants)),
        FrameCount.ONE,
        listOf(plants),
        "the watering"
    )

    private fun script(change: String, marks: String) {
        val calls = ArrayDeque(listOf(change, PROPOSE))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(MARK) -> marks
                asked.startsWith(LOOP_PROMPT) && "(Not proposed" in messages.last().text -> ASK
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Done."
            }
        }
    }

    private fun entryOf(path: RelativePath) = entry(
        path.value,
        metadata = NoteMetadata.NONE.copy(
            tasks = listOf("Water the fern", "Water the cactus").map {
                NoteTask(0, 0, it, false)
            }
        )
    )

    private suspend fun endOf(
        frame: TaskFrame = settled,
        task: String = "mark the watering of my plants as done",
        notes: List<RelativePath> = listOf(plants),
        openNote: RelativePath? = null
    ): AgentStep = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = Toolsets(
            mapOf(
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.completeTask,
                    ChangeTools.addTask,
                    ChangeTools.addTag,
                    AskUserTool(),
                    ProposeTool()
                )
            )
        ),
        frames = FrameSource { _, _, _, _, _, _, _, _ -> frame }
    )(
        TurnTask(task),
        VAULT,
        notes.map { entryOf(it) },
        ActionContext(
            "2026-11-25",
            notes = notes.map { it.bare() }
        ),
        openNote
    ).toList().last()

    private fun heldWith(): String = engine
        .generated
        .map { it.last().text }
        .lastOrNull {
            "(Not proposed" in it
        }.orEmpty()
        .substringAfter(delimiter = "does not say which: ")
        .substringBefore(". Ask the person")

    @Test
    fun `a task completed beside another the request could be about is held, and the person is asked`() = runTest {
        store.texts[plants] = WATERING

        script(COMPLETE, """{"E1":"yes","E2":"yes"}""")

        assertEquals(
            listOf(true, "- [ ] Water the fern; - [ ] Water the cactus"),
            listOf(endOf() is AgentStep.Asked, heldWith())
        )
    }

    @Test
    fun `a change to the only entry the request could be about is proposed`() = runTest {
        store.texts[plants] = WATERING

        script(COMPLETE, """{"E1":"yes","E2":"no"}""")

        assertEquals(
            listOf(true, ""),
            listOf(endOf() is AgentStep.Proposed, heldWith())
        )
    }

    // The 12B's blind pool, seed 10, 2026-12-04: "cancela la entrega del 28" changed the 28th of November, though the
    // model had marked no entry of the request, that line among them, and the 28th of October was read too.
    @Test
    fun `a change to a line the model does not mark as the request's is held, and the person is asked`() = runTest {
        store.texts[plants] = WATERING

        val marks = listOf("""{"E1":"no","E2":"yes"}""", """{"E1":"no","E2":"no"}""")

        val asked = marks.map {
            script(COMPLETE, it)
            endOf() is AgentStep.Asked
        }

        assertEquals(
            listOf(true, true),
            asked
        )
    }

    @Test
    fun `a change to a note is held when another shares its name and the request could be about both`() = runTest {
        store.texts[plants] = "Ferns."
        store.texts[garden] = "Roses."

        script(
            """{"tool":"add_tag","notes":["Home/Plants"],"tag":"green"}""",
            """{"N1":"yes","N2":"yes"}"""
        )

        val end = endOf(
            task = "tag my plants green",
            frame = settled.copy(words = "my plants"),
            notes = listOf(plants, garden)
        )

        assertEquals(
            listOf(true, setOf("Home/Plants", "Garden/Plants")),
            listOf(end is AgentStep.Asked, heldWith().split("; ").toSet())
        )
    }

    // The 12B's blind pool, seed 10, 2026-11-28: once a note the task names whole passed unheld, "move the
    // department meeting to Thursday" was proposed, though Department Meetings holds several meetings.
    @Test
    fun `a note whose whole name the task writes is still asked between its own entries`() = runTest {
        val hannah = RelativePath("People/Hannah Lee.md")
        store.texts[hannah] = WATERING

        script(
            COMPLETE.replace(
                "Home/Plants",
                hannah.bare()
            ),
            """{"E1":"yes","E2":"yes"}"""
        )

        val end = endOf(
            task = "mark the watering for hannah lee as done",
            frame = settled.copy(
                listOf(FrameTarget(hannah)),
                candidates = listOf(hannah)
            ),
            notes = listOf(hannah)
        )

        assertEquals(
            listOf(true, "- [ ] Water the fern; - [ ] Water the cactus"),
            listOf(end is AgentStep.Asked, heldWith())
        )
    }

    @Test
    fun `the open note, one the memory names and a change to several are the person's own words for it`() = runTest {
        store.texts[plants] = WATERING

        val ends = listOf(
            settled to plants,
            settled.copy(reason = FrameReason.MEMORY) to null,
            settled.copy(count = FrameCount.EVERY) to null
        ).map { (frame, openNote) ->
            script(COMPLETE, """{"E1":"yes","E2":"yes"}""")
            endOf(frame = frame, openNote = openNote) is AgentStep.Proposed
        }

        assertEquals(
            listOf(true, true, true),
            ends
        )
    }

    private companion object {
        const val MARK = "A request made to a notes app is about one"
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
        const val ASK = """{"tool":"ask_user","question":"Which one?","options":["One","Another"]}"""

        const val COMPLETE = """{"tool":"complete_task","note":"Home/Plants","text":"Water the fern"}"""

        const val WATERING = "## Watering\n- [ ] Water the fern\n- [ ] Water the cactus"
    }
}
