package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals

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
