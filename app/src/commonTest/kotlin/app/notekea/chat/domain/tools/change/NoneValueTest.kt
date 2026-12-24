package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A property's value in words is one the task, a note or what was read writes; any other is asked for. */
class NoneValueTest {
    private val started = NoteMetadata.NONE.copy(
        properties = listOf(NoteProperty("priority", PropertyValue.Text("urgent")))
    )

    private fun contextOf(task: String, memory: List<MemoryLine> = emptyList()) = ToolContext(
        VAULT,
        listOf(entry("Home.md"), entry("Work.md", metadata = started)),
        TurnTask(task),
        null,
        remembered = memory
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

            assertEquals(
                true,
                "ask the person for it with ask_user" in said("n/a", unsaid)
            )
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

    // "my sister" is Rosa by the memory, and the value was refused each time it was given.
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
    fun `a yes or no and a day with its time are no words to be written, no value at all is`() = runTest {
        assertEquals(
            listOf(true, true, true, true, false, false),
            listOf("True", "yes", "2026-12-24T10:00", "2026-12-24T10:00:00Z", "null", "2026-12-24 or so")
                .map { said(it, contextOf("set the priority of Home")).startsWith("set_property: added") }
        )
    }
}
