package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** `remember` and `forget` as tools of the loop (`docs/agent-memory.md`, "How a line is written"). */
class MemoryToolTest {
    // Whether [task] asks the chat itself to remember is the model's to read; a test says it.
    private fun contextOf(
        task: String,
        remembered: List<String> = emptyList(),
        isAsked: Boolean = true
    ) = ToolContext(
        vaultPath = VAULT,
        notes = listOf("People/Laura Castro.md", "Clips/Tomato tips.md").map { entry(path = it) },
        task = task,
        openNote = null,
        today = CalendarDate(year = 2026, month = 11, day = 16),
        remembered = remembered,
        words = SaidWords(WordsQuestions.REMEMBER to listOf(if (isAsked) task else ""))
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
    // note was made. What the person asks written down is a note's; asked remembered as well, the line is kept.
    @Test
    fun `what the person does not ask to be remembered is not, and the model is told of a note`() =
        runTest {
            val contexts = listOf(
                contextOf(task = "anota esto: vuelvo en marzo", isAsked = false),
                contextOf(task = "anota esto: vuelvo en marzo, y recuerda que prefiero notas cortas")
            )

            val said = contexts.map {
                MemoryTool.remember.run(
                    call = call(MemoryTool.remember, "prefiero notas cortas"),
                    context = it
                )
            }

            assertEquals(
                expected = listOf(true to 0, false to 1),
                actual = said.zip(contexts) { result, context ->
                    ("create_note" in result.forModel) to context.work.changes.size
                }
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
        val context = contextOf(
            task = "si guárdalo${PastedText.KEPT}El tren a Sintra cuesta 2,55 €.",
            isAsked = false
        )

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
