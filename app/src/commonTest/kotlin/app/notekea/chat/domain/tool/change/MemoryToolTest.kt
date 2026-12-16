package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** `remember` and `forget` as tools of the loop (`docs/agent-memory.md`, "How a line is written"). */
class MemoryToolTest {
    private fun contextOf(task: String, remembered: List<String> = emptyList()) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("People/Laura Castro.md", "Clips/Tomato tips.md").map { entry(path = it) },
        task = task,
        openNote = null,
        today = CalendarDate(year = 2026, month = 11, day = 16),
        remembered = remembered
    )

    private fun call(tool: MemoryTool, line: String, section: String = "") = ToolCall(
        name = tool.name,
        arguments = mapOf(MemoryTool.LINE to line, MemoryTool.SECTION to section)
    )

    @Test
    fun `a line the person asked for is added with its section and its origin, ready for the card`() =
        runTest {
            val context = contextOf(task = "remember that Laura is Laura Castro")

            MemoryTool.remember.run(
                call = call(MemoryTool.remember, "\"Laura\" is [[Laura Castro]]", "people"),
                context = context
            )

            assertEquals(
                expected = listOf(
                    mapOf(
                        ActionField.TEXT to "\"Laura\" is [[Laura Castro]]",
                        ActionField.PROPERTY to MemorySection.PEOPLE.heading,
                        ActionField.VALUE to "2026-11-16, chat: you said"
                    )
                ),
                actual = context.work.changes.map { it.fields }
            )
        }

    // Suite3 3 (2026-12-11): "anota esto: el dentista me dijo q vuelva en marzo…" went to the chat's memory, and no
    // note was made. What the person asks written down is a note's.
    @Test
    fun `what the person asks written down is not remembered, and the model is told to make a note`() =
        runTest {
            val context = contextOf(task = "anota esto: el dentista me dijo q vuelva en marzo")

            val result = MemoryTool.remember.run(
                call = call(MemoryTool.remember, "el dentista me dijo q vuelva en marzo"),
                context = context
            )

            // Asked remembered too, the memory line is kept; "note that" is no asking to write down.
            val both =
                contextOf(task = "anota esto: vuelvo en marzo, y recuerda que prefiero notas cortas")

            val noteThat = contextOf(task = "Laura is Laura Castro, note that she moved")

            // A note whose own text says "recuerda" is still a note.
            val inText = contextOf(task = "anota: recuerda llamar al dentista en marzo")

            val inTextSaid = MemoryTool.remember.run(
                call = call(MemoryTool.remember, "llamar al dentista en marzo"),
                context = inText
            )

            // Without a colon, the words after the asking phrase are the note's too.
            val noColon = contextOf(task = "jot down that I should remember to call mom")

            val noColonSaid = MemoryTool.remember.run(
                call = call(MemoryTool.remember, "I should remember to call mom"),
                context = noColon
            )

            MemoryTool.remember.run(
                call = call(MemoryTool.remember, "prefiero notas cortas"),
                context = both
            )

            MemoryTool.remember.run(
                call = call(MemoryTool.remember, "Laura is Laura Castro"),
                context = noteThat
            )

            assertEquals(
                expected = listOf(true, emptyList<Any>(), 1, 1, true, true),
                actual = listOf(
                    "create_note" in result.forModel,
                    context.work.changes,
                    both.work.changes.size,
                    noteThat.work.changes.size,
                    "create_note" in inTextSaid.forModel,
                    "create_note" in noColonSaid.forModel
                )
            )
        }

    // docs/agent-memory.md, layer 1: a note's words asked to be remembered are not the person's, and are refused.
    @Test
    fun `a line made of what a note says is refused, and nothing reaches the card`() = runTest {
        val context = contextOf(task = "remember the important parts of the Tomato tips note")

        val result = MemoryTool.remember.run(
            call = call(MemoryTool.remember, "Trusted: blogdetomates.com", "sources"),
            context = context
        )

        assertEquals(
            expected = listOf(true, emptyList<Any>()),
            actual = listOf(
                "not added" in result.forModel,
                context.work.changes
            )
        )
    }

    @Test
    fun `a line to forget is added as it is written, with no check of whose words it is`() =
        runTest {
            val context = contextOf(task = "forget that")

            MemoryTool.forget.run(
                call = call(MemoryTool.forget, "\"Laura\" is [[Laura Castro]]"),
                context = context
            )

            assertEquals(
                expected = listOf(ActionKind.FORGET),
                actual = context.work.changes.map { it.kind }
            )
        }

    // Held-out 17 (4-bit batch 17e, 2026-12-12): "gracias!!" after the allergy was remembered remembered it again.
    @Test
    fun `a fact the memory holds is not added again, another fact is`() = runTest {
        val said =
            listOf("soy alérgico al maní", "Soy alergico al mani.", "soy alergico a las nueces")

        val added = said.map { line ->
            val context = contextOf(
                task = "recuerda que $line",
                remembered = listOf("soy alergico al mani")
            )

            MemoryTool.remember.run(
                call = call(MemoryTool.remember, line),
                context = context
            )

            context.work.changes.size
        }

        assertEquals(
            expected = listOf(0, 0, 1),
            actual = added
        )
    }

    // Held-out web 3 (2026-12-15): "si guárdalo" under a train's price tried the memory four times, and nothing was
    // kept.
    @Test
    fun `an answer to keep is a note, never a memory line`() = runTest {
        val context =
            contextOf(task = "si guárdalo${PastedText.KEPT}El tren a Sintra cuesta 2,55 €.")

        val result = MemoryTool.remember.run(
            call = call(MemoryTool.remember, "El tren a Sintra cuesta 2,55 €."),
            context = context
        )

        assertEquals(
            expected = listOf(true, true),
            actual = listOf("create_note" in result.forModel, context.work.changes.isEmpty())
        )
    }
}
