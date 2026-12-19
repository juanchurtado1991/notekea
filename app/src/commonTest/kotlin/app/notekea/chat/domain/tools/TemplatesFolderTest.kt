package app.notekea.chat.domain.tools

import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A template is a note of the folder the vault's settings name, whatever it is called and in any language, never one
 * of a folder that only looks like it by its name (the developer, 2026-12-16: no lists of words).
 */
class TemplatesFolderTest {
    private fun templatesOf(setting: String): List<String> {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = emptyList(),
            task = "",
            openNote = null,
            templates = setting
        )

        return listOf("Modelos/Reunión.md", "Work/Templates/Plan.md", "Modelos viejos/Reunión.md", "Home.md")
            .filter { context.isTemplate(path = RelativePath(value = it)) }
    }

    @Test
    fun `a template is a note of the folder the settings name, and of none when they name none`() {
        assertEquals(
            expected = listOf(
                listOf("Modelos/Reunión.md"),
                listOf("Work/Templates/Plan.md"),
                emptyList()
            ),
            actual = listOf("Modelos", "Work/Templates/", "").map { templatesOf(setting = it) }
        )
    }
}
