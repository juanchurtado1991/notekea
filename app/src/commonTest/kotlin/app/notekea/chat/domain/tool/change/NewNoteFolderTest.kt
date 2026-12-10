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
 * named no folder. It goes to the folder set for new notes, else where the notes with all the template's tags are.
 */
class NewNoteFolderTest {
    private val notes = listOf(
        entry(path = "Templates/Recipe.md", metadata = tags("recipe")),
        entry(path = "Templates/Old/Recipe old.md", metadata = tags("recipe")),
        entry(path = "Templates/Old/Recipe older.md", metadata = tags("recipe")),
        entry(path = "Templates/Blank.md"),
        entry(path = "Cooking/Arepas.md", metadata = tags("recipe")),
        entry(path = "Cooking/Soup.md", metadata = tags("recipe")),
        entry(path = "Baking/Bread.md", metadata = tags("recipe")),
        entry(path = "Baking/Cake.md", metadata = tags("recipe")),
        entry(path = "Ideas/A.md", metadata = tags("recipe/idea")),
        entry(path = "Ideas/B.md", metadata = tags("recipe/idea")),
        entry(path = "Ideas/C.md", metadata = tags("recipe/idea")),
        entry(path = "Recipe one.md", metadata = tags("recipe")),
        entry(path = "Recipe two.md", metadata = tags("recipe")),
        entry(path = "Recipe three.md", metadata = tags("recipe"))
    )

    // The folder of the new note made from [template], with the new notes' folder set to [newNotes].
    private suspend fun folderOf(template: String, newNotes: String? = null): String? {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = notes,
            task = "make a note for my new dish from the recipe template",
            openNote = null,
            newNotes = newNotes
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

    // Baking and Cooking tie, two notes each: the first by path. Not the templates' folders, the root, nor the notes
    // whose tag is only nested under the template's, though each holds more.
    @Test
    fun `a note from a template goes where the notes with its tags are, the folder set for new notes first`() =
        runTest {
            assertEquals(
                expected = listOf("Baking", null, "Inbox"),
                actual = listOf(
                    folderOf(template = "Templates/Recipe"),
                    folderOf(template = "Templates/Blank"),
                    folderOf(template = "Templates/Recipe", newNotes = "Inbox")
                )
            )
        }
}
