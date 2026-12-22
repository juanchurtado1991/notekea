package app.notekea.chat.domain.context

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The turn's steps kept aside (`docs/agent-loop.md`, "A memory of the turn's steps"): from the web's evaluation of
 * 2026-11-16, three pages on memorizing read first were dropped for the twelve note sections read after them, and the
 * answer found nothing.
 */
class StepMemoryBudgetTest {
    private val engine = FakeLlmEngine()
    private val memory = FakeStepMemory()

    private val page = "fetch \"https://athenify.io/es\":\nMemorizing\n\nSpaced repetition helps memorizing."

    private val sections = (1..9).map {
        "read \"Applied statistics\" section $it:\n\n".padEnd(400, 'x')
    }

    private fun budget(memory: StepMemory?) = ContextBudget(
        engine,
        710,
        "The task.",
        100,
        memory,
        "the best ways of memorizing, with sources",
        "turn"
    )

    @Test
    fun `a page dropped for the notes read after it comes back in the part the task needs`() = runTest {
        val fitted = budget(memory = memory).fit(listOf(page) + sections)

        val recalled = fitted.entries[1]

        assertTrue(recalled.startsWith(ContextBudget.RECALLED))

        assertEquals(
            listOf(true, true),
            listOf(
                "Spaced repetition helps memorizing." in recalled,
                "From step 1, fetch \"https://athenify.io/es\":" in recalled
            )
        )
    }

    @Test
    fun `with no memory, or nothing the task needs, what was dropped is only said`() = runTest {
        val alone = budget(memory = null).fit(listOf(page) + sections)
        val unneeded = budget(memory = memory).fit(sections + sections)

        assertEquals(
            listOf(false, false),
            listOf(alone, unneeded).map { fitted ->
                fitted.entries.any { it.startsWith(ContextBudget.RECALLED) }
            }
        )
    }

    @Test
    fun `what a turn kept is forgotten when it ends`() = runTest {
        val budget = budget(memory)
        budget.fit(listOf(page) + sections)
        budget.forget()
        assertEquals(emptyMap(), memory.kept)
    }

    @Test
    fun `the model asks back what it needs from the results no longer shown`() = runTest {
        val budget = budget(memory)
        val entries = listOf(page) + sections
        val dropped = budget.fit(entries).dropped

        val asked = budget.recalled(
            "spaced repetition",
            entries,
            (0 until dropped).toSet()
        )

        val missing = budget.recalled(
            "arepas",
            entries,
            (0 until dropped).toSet()
        )

        assertEquals(
            listOf(true, true, false),
            listOf(
                asked.orEmpty().contains("Spaced repetition helps memorizing."),
                missing.orEmpty().contains("nothing about it"),
                budget.recalled(
                    about = "spaced repetition",
                    entries = entries,
                    hidden = emptySet()
                ) != null
            )
        )
    }

    // The user's design: a small model holds less in mind when it can ask back what it read. Nothing was dropped
    // in the web's fourth run, so the memory was never asked; the long results are now folded on purpose.
    @Test
    fun `long results before the last three are folded to their first line, and recall brings them back`() = runTest {
        val long = { text: String ->
            "$text\n\n" + "Spaced repetition helps memorizing. ".repeat(20)
        }

        val entries = listOf(long("fetch \"https://athenify.io/es\":"), "write_note: added.") +
            (2..4).map { long("read \"Notes $it\":") }

        val budget = ContextBudget(
            engine,
            4_000,
            "The task.",
            100,
            memory,
            "memorizing",
            "turn",
            3
        )

        val shown = budget.shown(entries)

        val recalled = budget.recalled(
            "spaced repetition",
            entries,
            shown.hidden
        )

        assertEquals(
            listOf(
                ContextBudget.foldedLine(
                    1,
                    entries[0]
                ),
                "write_note: added."
            ) + entries.drop(2),
            shown.entries
        )

        assertEquals(
            listOf(entries, setOf(0), true),
            listOf(
                budget.fit(entries).entries,
                shown.hidden,
                recalled.orEmpty().contains("From step 1, fetch")
            )
        )
    }

    @Test
    fun `with no memory nothing is folded`() = runTest {
        val entries = (1..5).map {
            "read \"Notes $it\":\n\n" + "x".repeat(800)
        }

        val shown = ContextBudget(
            llmEngine = engine,
            tokens = 4_000,
            fixed = "The task.",
            replyTokens = 100,
            wholeLast = 3
        ).shown(entries)

        assertEquals(entries, shown.entries)
    }

    @Test
    fun `the line said for what was dropped tells to recall it when it is kept`() = runTest {
        val line = budget(memory = memory)
            .fit(listOf(page) + sections)
            .entries
            .first()

        assertTrue("recall what you need" in line)
    }

    @Test
    fun `a result is cut into its first line and its paragraphs, a long one at the most`() {
        val long = "b".repeat(900)

        assertEquals(
            listOf(
                "read \"Ideas\":",
                "First.\n\nSecond.",
                "b".repeat(700),
                "b".repeat(200)
            ),
            StepChunks.of("read \"Ideas\":\nFirst.\n\nSecond.\n\n$long")
        )
    }
}
