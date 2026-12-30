package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestion
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.model.WordsReader
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class NoneValueTest {
    private val started = NoteMetadata.NONE.copy(
        properties = listOf(NoteProperty("priority", PropertyValue.Text("urgent")))
    )

    private fun contextOf(
        task: String,
        memory: List<MemoryLine> = emptyList(),
        left: String = ""
    ) = ToolContext(
        VAULT,
        listOf(entry("Home.md"), entry("Work.md", metadata = started)),
        TurnTask(task),
        null,
        remembered = memory,
        words = SaidWords(WordsQuestions.LEFT_TO_CHAT to listOf(left))
    )

    private suspend fun said(value: String, context: ToolContext): String = replyOf(
        ChangeTools.setProperty,
        context,
        "notes" to "Home",
        "property" to "priority",
        "value" to value
    )

    @Test
    fun `a none the task writes is the value, one it does not write is asked for, in any language, each time`() =
        runTest {
            val unsaid = contextOf("set a priority on Home")

            assertEquals(
                listOf(true, false, false, false),
                listOf(
                    said("none", contextOf("set the priority of Home to none")),
                    said("none", unsaid),
                    said("none", unsaid),
                    said("keine", contextOf("gib Home eine priority"))
                ).map { it.startsWith("set_property: added") }
            )

            assertEquals(true, "ask the person for it with ask_user" in said("n/a", unsaid))
        }

    @Test
    fun `a value a note holds for the property, one that was read, and one that is no word are taken`() = runTest {
        val read = contextOf("set the priority of Home as its plan says").apply {
            reads.add(RelativePath("Plan.md"), "Home goes first, priority: highest.")
        }

        assertEquals(
            listOf(true, true, true, true),
            listOf(
                said("urgent", contextOf("set a priority on Home")),
                said("highest", read),
                said("2", contextOf("set a priority on Home")),
                said("true", contextOf("set a priority on Home"))
            ).map { it.startsWith("set_property: added") }
        )
    }

    @Test
    fun `a value of a note the turn read with its tool is taken, and not before it is read`() = runTest {
        val plan = RelativePath("Plan.md")
        val store = FakeNoteContentStore().apply { texts[plan] = "Home goes first, priority: highest." }
        val task = TurnTask("set the priority of Home as its plan says")
        val context = ToolContext(VAULT, listOf(entry("Home.md"), entry(plan.value)), task, null)

        val unread = said("highest", context)
        replyOf(ReadTool(NoteTextCache(store)), context, ReadTool.NOTE to "Plan")

        assertEquals(
            listOf(false, true),
            listOf(unread, said("highest", context)).map { it.startsWith("set_property: added") }
        )
    }

    @Test
    fun `a value the memory says is taken, and no other`() = runTest {
        val memory = listOf(MemoryLine(MemorySection.PEOPLE, "Mi hermana es Rosa", null))
        val context = contextOf("pon a mi hermana en la priority de Home", memory)

        assertEquals(
            listOf(true, false),
            listOf(said("Rosa", context), said("Marta", context)).map { it.startsWith("set_property: added") }
        )
    }

    @Test
    fun `a value the person wrote before is taken, one only the chat wrote is asked for`() = runTest {
        fun after(said: List<String>, answer: String) = ToolContext(
            VAULT,
            listOf(entry("Home.md")),
            TurnTask("setz die priority auch bei Home"),
            null,
            lastAnswer = answer,
            said = said,
            words = SaidWords()
        )

        assertEquals(
            listOf(true, false),
            listOf(
                said("dringend", after(listOf("priority von Work ist dringend"), "Gut.")),
                said("dringend", after(listOf("setz eine priority bei Work"), "Work ist jetzt dringend."))
            ).map { it.startsWith("set_property: added") }
        )
    }

    @Test
    fun `a value the task writes in a script without spaces is taken, and one it does not write is not`() = runTest {
        val task = contextOf("Homeのpriorityを完了にして")

        assertEquals(
            listOf(true, false),
            listOf(said("完了", task), said("進行中", task)).map { it.startsWith("set_property: added") }
        )
    }

    @Test
    fun `a value the person leaves to the chat is taken, and one no reply says is left is asked for`() = runTest {
        val left = contextOf("ponle a Home la priority que mejor le vaya", left = "la priority que mejor le vaya")
        val unread = ToolContext(VAULT, listOf(entry("Home.md")), TurnTask("set a priority on Home"), null)

        assertEquals(
            listOf(true, false),
            listOf(said("vital", left), said("vital", unread)).map { it.startsWith("set_property: added") }
        )
    }

    @Test
    fun `what the person answered when asked for the value is read as well`() = runTest {
        val asked = mutableListOf<String>()

        val words = object : WordsReader {
            override suspend fun of(question: WordsQuestion, text: String): Map<String, String> {
                if (question == WordsQuestions.LEFT_TO_CHAT) asked += text
                return SaidWords().of(question, text)
            }
        }

        val task = TurnTask("set a priority on Home").answered("Which priority?", "elige tú")
        said("urgent", ToolContext(VAULT, listOf(entry("Home.md")), task, null, words = words))

        assertEquals(listOf("set a priority on Home\nelige tú"), asked)
    }

    @Test
    fun `a value only the chat's question says is taken once the person says yes to it`() = runTest {
        val task = TurnTask("ponle una priority a Home")
        val yesNo = listOf("Sí", "No")
        val yes = SaidWords(WordsQuestions.ACCEPTED to listOf("Sí"))

        val asked = listOf(
            task.answered("¿Le pongo vital?", "Sí", yesNo) to yes,
            task.answered("¿Cuál le pongo?", "vital", listOf("vital", "normal")) to SaidWords(),
            task.answered("¿Le pongo vital?", "No", yesNo) to SaidWords(),
            task.answered("¿Le pongo vital?", "Sí", yesNo) to null,
            task.answered("¿Le pongo vital o normal?", "Sí, normal", listOf("vital", "normal")) to yes
        )

        assertEquals(
            listOf(true, true, false, false, false),
            asked
                .map { (said, words) -> ToolContext(VAULT, listOf(entry("Home.md")), said, null, words = words) }
                .map { said("vital", it).startsWith("set_property: added") }
        )
    }

    @Test
    fun `true or false and a day with its time are no words to be written, a no or no value at all is`() = runTest {
        assertEquals(
            listOf(true, true, true, false, false, false, false),
            listOf("True", "2026-12-24T10:00", "2026-12-24T10:00:00Z", "yes", "no", "null", "2026-12-24 or so")
                .map { said(it, contextOf("set the priority of Home")).startsWith("set_property: added") }
        )
    }
}
