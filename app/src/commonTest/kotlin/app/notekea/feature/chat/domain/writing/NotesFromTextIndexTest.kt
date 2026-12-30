package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class NotesFromTextIndexTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader(),
        GhostModelJson()
    )

    @Test
    fun `a part titled as the folder is the index's own text, written once beside the links to the others`() = runTest {
        engine.reply = { NOTES }

        val step = ActionStep(ActionKind.NOTES_FROM_TEXT, folder = RelativePath("Garden"))

        val written = compose(step, TurnTask(PASTED), VAULT, emptyList()) as Outcome.Success
        val content = written.value.content

        assertEquals(
            listOf(
                listOf("Garden/Garden.md", "Garden/Tomatoes.md"),
                "# Garden\n\nA small plot behind the house.\n\n- [[Tomatoes]]\n"
            ),
            listOf(content.map { it.path.value }, content.first().text)
        )
    }

    @Test
    fun `the figures and addresses the notes left out of the text are told, and those they made up`() = runTest {
        engine.reply = { noteOf("Tomaten", "Gepflanzt 2019, 45 Stück.") }

        val pasted = "mach Notizen daraus:\nGepflanzt 2019 für 380 Euro, siehe https://garten.de/tomaten"

        val written = compose(
            ActionStep(ActionKind.NOTES_FROM_TEXT, folder = RelativePath("Garten")),
            TurnTask(pasted),
            VAULT,
            emptyList()
        ).valueOrNull()

        assertEquals(
            listOf(listOf("380", "https://garten.de/tomaten"), listOf("45")),
            listOf(written?.dropped, written?.unbacked)
        )
    }

    private suspend fun writtenOf(pasted: String): Any = when (
        val written = compose(
            ActionStep(ActionKind.NOTES_FROM_TEXT, folder = RelativePath("Garden")),
            TurnTask(pasted),
            VAULT,
            emptyList()
        )
    ) {
        is Outcome.Success -> written.value.content.map { it.path.name to it.text }
        is Outcome.Failure -> written.error
    }

    private fun noteOf(title: String, text: String) = """{"notes":[{"title":"$title","text":"$text"}]}"""

    @Test
    fun `two parts that give their notes one title make one note of both texts`() = runTest {
        val replies = ArrayDeque(listOf(noteOf("Tomatoes", "Six hours of sun."), noteOf("tomatoes", "Deep watering.")))
        engine.reply = { replies.removeFirst() }

        assertEquals(
            true,
            "Tomatoes.md" to "# Tomatoes\n\nSix hours of sun.\n\nDeep watering.\n" in writtenOf(LONG) as List<*>
        )
    }

    @Test
    fun `a part whose notes cannot be read is asked again in halves`() = runTest {
        engine.reply = { messages ->
            val part = messages.last().text.substringAfter("Text:\n")

            when {
                part.length > HALF -> """{"notes":[{"title":"Cut"""
                part.startsWith("a") -> noteOf("Sun", "Six hours.")
                else -> noteOf("Water", "Twice a week.")
            }
        }

        val names = (writtenOf(LONG) as List<*>).map { (it as Pair<*, *>).first }

        assertEquals(listOf("Garden.md", "Sun.md", "Water.md"), names)
    }

    @Test
    fun `a part that still cannot be read stops the step, never left out in silence`() = runTest {
        engine.reply = { messages ->
            val part = messages.last().text.substringAfter("Text:\n")
            if (part.startsWith("a")) noteOf("Sun", "Six hours.") else "{"
        }

        assertEquals(ActionProblem.NotesUnread, writtenOf(LONG))
    }

    private companion object {
        const val HALF = 2_500

        val LONG = listOf("a", "a", "b", "b").joinToString("\n\n") { it.repeat(2_400) }

        const val PASTED = "The garden is a small plot behind the house.\n\n" +
            "Tomatoes want six hours of sun and deep watering twice a week."

        const val NOTES = """{"notes":[{"title":"garden","text":"A small plot behind the house."},""" +
            """{"title":"Tomatoes","text":"Six hours of sun, deep watering twice a week."}]}"""
    }
}
