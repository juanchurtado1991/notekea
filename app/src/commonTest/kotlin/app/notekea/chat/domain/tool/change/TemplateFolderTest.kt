package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-09: a meeting note made from the meeting template went to the vault's root, as the task
 * named no folder. It goes where the notes with the template's tags are.
 */
class TemplateFolderTest {
    // The folder of the new note made from [template].
    private suspend fun folderOf(template: String): String? {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(
                entry(path = "Templates/Recipe.md", metadata = tags("recipe")),
                entry(path = "Templates/Blank.md"),
                entry(path = "Cooking/Arepas.md", metadata = tags("recipe")),
                entry(path = "Cooking/Soup.md", metadata = tags("recipe")),
                entry(path = "Recipe ideas.md", metadata = tags("recipe")),
                entry(path = "Books/Dune.md", metadata = tags("book"))
            ),
            task = "make a note for my new dish from the recipe template",
            openNote = null
        )

        ChangeTools.createNote.run(
            call = ToolCall(
                name = ChangeTools.createNote.name,
                arguments = mapOf("title" to "Pupusas", "template" to template)
            ),
            context = context
        )

        return context.work.changes.singleOrNull()?.get(field = ActionField.FOLDER)
    }

    @Test
    fun `a note from a template goes where the notes with its tags are, and stays unplaced without tags`() =
        runTest {
            assertEquals(
                expected = listOf("Cooking", null),
                actual = listOf(
                    folderOf(template = "Templates/Recipe"),
                    folderOf(template = "Templates/Blank")
                )
            )
        }
}
