package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** `remember` and `forget` as tools of the loop. */
class MemoryToolTest {
    // Whether [task] asks the chat itself to remember is the model's to read; a test says it.
    private fun contextOf(
        task: String,
        remembered: List<String> = emptyList(),
        isAsked: Boolean = true,
        trusted: String = "",
        untrusted: String = "",
        kept: String? = null
    ) = ToolContext(
        VAULT,
        listOf("People/Laura Castro.md", "Clips/Tomato tips.md").map { entry(it) },
        TurnTask(task, kept = kept),
        null,
        CalendarDate(2026, 11, 16),
        remembered = remembered.map { MemoryLine(MemorySection.PLACES, it, null) },
        words = SaidWords(
            WordsQuestions.REMEMBER to listOf(if (isAsked) task else ""),
            WordsQuestions.SITES_JUDGED to listOf(trusted, untrusted)
        )
    )

    private fun call(tool: MemoryTool, line: String, section: String = "about") = ToolCall(
        tool.name,
        mapOf(MemoryTool.LINE to line, MemoryTool.SECTION to section)
    )

    @Test
    fun `a line the person asked for is added with its section and its origin, ready for the card`() = runTest {
        val context = contextOf("remember that Laura is Laura Castro")

        MemoryTool.remember.run(
            call(MemoryTool.remember, "\"Laura\" is [[Laura Castro]]", "people"),
            context
        )

        assertEquals(
            listOf(
                mapOf(
                    ActionField.TEXT to "\"Laura\" is [[Laura Castro]]",
                    ActionField.PROPERTY to MemorySection.PEOPLE.heading,
                    ActionField.VALUE to "2026-11-16, chat: you said"
                )
            ),
            context.work.changes.map { it.fields }
        )
    }

    // The review of 2026-12-28: compared as sets of words, the second was said to be in the memory already.
    @Test
    fun `the same words in another order are another fact`() = runTest {
        val said = "remember that Laura works for Ana"
        val context = contextOf(said, listOf("Ana works for Laura"))
        MemoryTool.remember.run(call(MemoryTool.remember, "Laura works for Ana"), context)

        assertEquals(1, context.work.changes.size)
    }

    // A section not read put the line under People and names, where a turn no word of it matches never sees it.
    @Test
    fun `a line of a section that is not read is refused with the sections, never put with the people`() = runTest {
        val said = listOf("", "how", "ANSWERS").map { section ->
            val context = contextOf("remember that I like short answers")
            val result = MemoryTool.remember.run(call(MemoryTool.remember, "I like short answers", section), context)

            result.forModel.substringBefore(". Call") to
                context.work.changes.map { it[ActionField.PROPERTY] }
        }

        val refused = "remember: not added, its section is one of people, places, areas, answers, about, sources."

        assertEquals(
            listOf(
                refused to emptyList<String?>(),
                refused to emptyList<String?>(),
                "remember: added to the proposal" to listOf<String?>(MemorySection.ANSWERS.heading)
            ),
            said
        )
    }

    @Test
    fun `the grammar admits a line's section only among those the memory has`() {
        assertEquals(
            true,
            "\"section\":{\"enum\":[\"people\",\"places\",\"areas\",\"answers\",\"about\",\"sources\"]}" in
                ToolRegistry(listOf(MemoryTool.remember)).schema()
        )
    }

    // Suite3 3 (2026-12-11): "anota esto: el dentista me dijo q vuelva en marzo…" went to the chat's memory, and no
    // note was made. What the person asks written down is a note's; asked remembered as well, the line is kept.
    @Test
    fun `what the person does not ask to be remembered is not, and the model is told of a note`() = runTest {
        val contexts = listOf(
            contextOf("anota esto: vuelvo en marzo", isAsked = false),
            contextOf("anota esto: vuelvo en marzo, y recuerda que prefiero notas cortas")
        )

        val said = contexts.map {
            MemoryTool.remember.run(
                call(MemoryTool.remember, "prefiero notas cortas"),
                it
            )
        }

        assertEquals(
            listOf(true to 0, false to 1),
            said.zip(contexts) { result, context ->
                ("create_note" in result.forModel) to context.work.changes.size
            }
        )
    }

    @Test
    fun `what the person says of sites is kept in the app's own lines, whatever the model writes`() = runTest {
        val context = contextOf(
            "remember to rely on fao.org and never on blogdetomates.com",
            trusted = "fao.org",
            untrusted = "blogdetomates.com"
        )

        MemoryTool.remember.run(
            call(MemoryTool.remember, "Trusted: fao.org, blogdetomates.com", "people"),
            context
        )

        assertEquals(
            listOf("Trusted: fao.org", "Not trusted: blogdetomates.com").map { it to MemorySection.SOURCES.heading },
            context.work.changes.map { it[ActionField.TEXT] to it[ActionField.PROPERTY] }
        )
    }

    @Test
    fun `a line that trusts a site the person does not judge is refused, one that only names it is kept`() = runTest {
        val context = contextOf("remember that my blog is garten.de, not trusted yet")

        listOf("Trusted: garten.de", "my blog is garten.de").forEach {
            MemoryTool.remember.run(
                call(MemoryTool.remember, it, "about"),
                context
            )
        }

        assertEquals(
            listOf("my blog is garten.de"),
            context.work.changes.map { it[ActionField.TEXT] }
        )
    }

    // docs/agent-memory.md, layer 1: a note's words asked to be remembered are not the person's, and are refused.
    @Test
    fun `a line made of what a note says is refused, and nothing reaches the card`() = runTest {
        val context = contextOf("remember the important parts of the Tomato tips note")

        val result = MemoryTool.remember.run(
            call(MemoryTool.remember, "Trusted: blogdetomates.com", "sources"),
            context
        )

        assertEquals(
            listOf(true, emptyList<Any>()),
            listOf(
                "not added" in result.forModel,
                context.work.changes
            )
        )
    }

    @Test
    fun `a line to forget is added as it is written, with no check of whose words it is`() = runTest {
        val context = contextOf("forget that", listOf("\"Laura\" is [[Laura Castro]]"))

        MemoryTool.forget.run(
            call(MemoryTool.forget, "\"Laura\" is [[Laura Castro]]"),
            context
        )

        assertEquals(
            listOf(ActionKind.FORGET),
            context.work.changes.map { it.kind }
        )
    }

    @Test
    fun `a line to forget is the memory's own, whatever its case, accents or missing words`() = runTest {
        val held = listOf("Soy alérgico al maní", "Prefiero notas cortas", "Prefiero notas en español")

        val forgotten = listOf("soy alergico al mani", "alérgico al maní", "Prefiero notas").map { line ->
            val context = contextOf("olvida que $line", held)
            val said = MemoryTool.forget.run(call(MemoryTool.forget, line), context).forModel
            context.work.changes.map { it[ActionField.TEXT] } to said.substringBefore("\nCall")
        }

        assertEquals(
            listOf(
                listOf("Soy alérgico al maní") to "forget: added to the proposal. Call propose when the task asks " +
                    "nothing more.",
                listOf("Soy alérgico al maní") to "forget: added to the proposal. Call propose when the task asks " +
                    "nothing more.",
                emptyList<String?>() to "forget: not added, 2 lines of the memory read \"Prefiero notas\":\n" +
                    "- Prefiero notas cortas\n- Prefiero notas en español"
            ),
            forgotten
        )
    }

    @Test
    fun `a line the memory does not hold is refused with the lines it does`() = runTest {
        val said = listOf(listOf("I like tea"), emptyList()).map { held ->
            val context = contextOf("forget my allergy", held)
            val result = MemoryTool.forget.run(call(MemoryTool.forget, "allergic to nuts"), context)
            context.work.changes.size to result.forModel.substringBefore("\nCall")
        }

        assertEquals(
            listOf(
                0 to "forget: not added, no line of the memory reads \"allergic to nuts\":\n- I like tea",
                0 to "forget: not added, the memory holds no line."
            ),
            said
        )
    }

    // Held-out 17 (4-bit batch 17e, 2026-12-12): "gracias!!" after the allergy was remembered remembered it again.
    @Test
    fun `a fact the memory holds is not added again, another fact is`() = runTest {
        val said = listOf("soy alérgico al maní", "Soy alergico al mani.", "soy alergico a las nueces")

        val added = said.map { line ->
            val context = contextOf(
                "recuerda que $line",
                listOf("soy alergico al mani")
            )

            MemoryTool.remember.run(
                call(MemoryTool.remember, line),
                context
            )

            context.work.changes.size
        }

        assertEquals(
            listOf(0, 0, 1),
            added
        )
    }

    // The memory was cut in silence, and asking again was answered that it is held already.
    @Test
    fun `a line held that no turn is given is said to be left out when asked for again`() = runTest {
        val long = List(40) { "The notes of the team number $it go in the folder of the year they were written in" }

        val said = listOf(long.first(), long.last()).map { line ->
            MemoryTool.remember
                .run(call(MemoryTool.remember, line), contextOf("remember that $line", long))
                .forModel
        }

        assertEquals(listOf(false, true), said.map { "left out" in it })
    }

    // Held-out web 3 (2026-12-15): "si guárdalo" under a train's price tried the memory four times, and nothing was
    // kept.
    @Test
    fun `an answer to keep is a note, never a memory line`() = runTest {
        val context = contextOf(
            "si guárdalo",
            isAsked = false,
            kept = "El tren a Sintra cuesta 2,55 €."
        )

        val result = MemoryTool.remember.run(
            call(MemoryTool.remember, "El tren a Sintra cuesta 2,55 €."),
            context
        )

        assertEquals(
            listOf(true, true),
            listOf("create_note" in result.forModel, context.work.changes.isEmpty())
        )
    }
}
