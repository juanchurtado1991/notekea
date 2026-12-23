package app.notekea.chat.domain.tools

import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A template is a note of the folder the vault's settings name, whatever it is called and in any language, never one of
 * a folder that only looks like it by its name.
 */
class TemplatesFolderTest {
    private fun templatesOf(setting: String): List<String> {
        val context = ToolContext(
            VAULT,
            emptyList(),
            TurnTask(""),
            null,
            templates = setting
        )

        return listOf("Modelos/Reunión.md", "Work/Templates/Plan.md", "Modelos viejos/Reunión.md", "Home.md")
            .filter { context.isTemplate(RelativePath(it)) }
    }

    @Test
    fun `a template is a note of the folder the settings name, and of none when they name none`() {
        assertEquals(
            listOf(
                listOf("Modelos/Reunión.md"),
                listOf("Work/Templates/Plan.md"),
                emptyList()
            ),
            listOf("Modelos", "Work/Templates/", "").map { templatesOf(it) }
        )
    }

    @Test
    fun `a template is one too in a folder that writes its accents apart`() {
        val context = ToolContext(VAULT, emptyList(), TurnTask(""), null, templates = "dise\u00F1os")
        assertEquals(true, context.isTemplate(RelativePath("Disen\u0303os/Plan.md")))
    }
}
