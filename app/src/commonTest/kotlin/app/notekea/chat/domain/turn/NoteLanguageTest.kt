package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.AskedLine
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.candidate
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeLineTool
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A request in another language than its note writes no word of the line it changes (the conversations of 2026-12-27):
 * the rule judges by what it says in the note's, and the person is asked only when that tells no line either.
 */
class NoteLanguageTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()

    // The lines asked about when the turn on [request], its thing said by [words], changes [line] of [lines]; none when
    // the card is shown. The model names the languages as [languages], the note's first, and says it as [said].
    private suspend fun askedOf(
        request: String,
        words: String,
        lines: List<String>,
        line: String,
        languages: Pair<String, String>,
        said: String
    ): List<String> {
        val note = candidate("Home/Plan.md", lines)
        store.texts[note.path] = lines.joinToString("\n")

        val calls = ArrayDeque(
            listOf("""{"tool":"change_line","note":"Home/Plan","line":"$line","text":"$line, ok"}""")
        )

        engine.reply = { messages ->
            val prompt = messages.first().text

            when {
                prompt.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                prompt == FramePrompts.LANGUAGES -> """{"note":"${languages.first}","request":"${languages.second}"}"""
                prompt == FramePrompts.SAID -> said
                else -> RouteReply.of("organize")
            }
        }

        val asked = AskedLine.of(words, request, note, listOf(note), null)
        val target = FrameTarget(note.path, note.entries, asked = asked)
        val frame = TaskFrame(listOf(target), FrameCount.ONE, listOf(note.path), words, isOfLine = true)

        val end = loopTurn(
            engine,
            NoteTextCache(store),
            Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeLineTool(NoteTextCache(store)), ProposeTool()))),
            FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask(request),
            VAULT,
            listOf(entry(note.path.value)),
            ActionContext("2026-11-17", notes = listOf("Home/Plan")),
            null
        ).toList().last()

        assertEquals(true, end is AgentStep.Asked || end is AgentStep.Proposed)
        return (end as? AgentStep.Asked)?.options.orEmpty()
    }

    // What the model was asked by [prompt], the request it was given with it.
    private fun toldBy(prompt: String): List<String> =
        engine.generated.filter { it.first().text == prompt }.map { it.last().text }

    private suspend fun askedOfSoup(said: String, note: String = "English"): List<String> =
        askedOf(SOUP, "de soep", MENU, MENU[1], note to "Dutch", said)

    @Test
    fun `a line is told by the request in the language of its note, both ways, and nothing is asked`() = runTest {
        val tasks = listOf("- [ ] Renew the passport", "- [ ] Water the plants")
        val steps = listOf("- Mezclar la harina", "- Hornear la masa cuarenta minutos", "- Dejar enfriar")

        val asked = listOf(
            askedOfSoup(THURSDAY),
            askedOf(
                "borra lo de renovar el pasaporte",
                "renovar el pasaporte",
                tasks,
                tasks[0],
                "English" to "Spanish",
                """{"request":"delete the one about renewing the passport","words":"renewing the passport"}"""
            ),
            askedOf(
                "cut the baking to twenty minutes",
                "the baking",
                steps,
                steps[1],
                "Spanish" to "English",
                """{"request":"baja a veinte minutos lo de hornear","words":"lo de hornear"}"""
            )
        )

        assertEquals(List(3) { emptyList() }, asked)
    }

    @Test
    fun `a thing no line writes in any language is asked about`() = runTest {
        val visits = listOf("- 10:00 Carla", "- 12:00 Berta")
        val said = """{"request":"move the appointment to 4pm","words":"the appointment"}"""

        val asked = askedOf("mueve la cita a las 4", "la cita", visits, visits[0], "English" to "Spanish", said)

        assertEquals(listOf(visits, 1), listOf(asked, toldBy(FramePrompts.SAID).size))
    }

    @Test
    fun `a reply that is empty or cannot be read leaves the question`() = runTest {
        val replies = listOf("", "the soup", """{"request":"","words":"the soup"}""")
        assertEquals(List(3) { MENU }, replies.map { askedOfSoup(it) })
        assertEquals(MENU, askedOfSoup(THURSDAY, note = ""))
    }

    @Test
    fun `the model says the request without the lines, and only in a language that is another`() = runTest {
        askedOfSoup(THURSDAY)
        val told = toldBy(FramePrompts.SAID)
        askedOfSoup(THURSDAY, note = "Dutch")

        assertEquals(
            listOf(true, false, 1, 2),
            listOf(
                SOUP in told.single(),
                MENU.any { it in told.single() },
                toldBy(FramePrompts.SAID).size,
                toldBy(FramePrompts.LANGUAGES).size
            )
        )
    }

    @Test
    fun `no language is asked about when the request writes a word of the line`() = runTest {
        val said = "make the Thursday soup a stew"
        val asked = askedOf(said, "the soup", MENU, MENU[1], "English" to "English", THURSDAY)

        assertEquals(listOf(emptyList<String>(), 0), listOf(asked, toldBy(FramePrompts.LANGUAGES).size))
    }

    private companion object {
        const val SOUP = "maak van de soep op donderdag een stoofpot"
        const val THURSDAY = """{"request":"make a stew of the soup on Thursday","words":"the soup"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Ok."}"""
        val MENU = listOf("- Monday: omelette", "- Thursday: lentil soup", "- Friday: fried rice")
    }
}
