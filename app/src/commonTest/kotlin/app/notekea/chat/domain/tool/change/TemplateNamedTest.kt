package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out case 20 (12B at 3 bits, 2026-12-10): "make a meeting note for my call w marta tomorrow, use the template"
 * gave create_note the template's text; it was left out as unnamed and the note was made empty at the root.
 */
class TemplateNamedTest {
    private val task = "make a meeting note for my call w marta tomorrow, use the template"

    private suspend fun saidFor(template: String): Pair<String, Int> {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Templates/Meeting.md", "Meetings/1-1 Ana.md").map { entry(path = it) },
            task = task,
            openNote = null
        )

        val said = ChangeTools.createNote.run(
            call = ToolCall(
                name = ChangeTools.createNote.name,
                arguments = mapOf("title" to "Meeting with Marta", "template" to template)
            ),
            context = context
        )

        return said.forModel to context.work.changes.size
    }

    @Test
    fun `a template asked for but given as its text is refused, the vault's templates named`() =
        runTest {
            val said = "create_note: not added. A template is given by the name of its note, never its " +
                "text. The vault's templates: \"Templates/Meeting\". Call create_note again with the " +
                "template's name."

            assertEquals(
                expected = said to 0,
                actual = saidFor(template = "date: {{date}}\n# {{title}}\n\n## Agenda")
            )
        }

    @Test
    fun `a template given by its name is added`() = runTest {
        assertEquals(expected = 1, actual = saidFor(template = "Templates/Meeting").second)
    }
}
