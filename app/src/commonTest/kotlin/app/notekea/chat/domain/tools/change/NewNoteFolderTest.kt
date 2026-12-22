package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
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
        entry("Templates/Recipe.md", metadata = tags("recipe")),
        entry("Templates/Old/Recipe old.md", metadata = tags("recipe")),
        entry("Templates/Old/Recipe older.md", metadata = tags("recipe")),
        entry("Templates/Blank.md"),
        entry("Cooking/Arepas.md", metadata = tags("recipe")),
        entry("Cooking/Soup.md", metadata = tags("recipe")),
        entry("Baking/Bread.md", metadata = tags("recipe")),
        entry("Baking/Cake.md", metadata = tags("recipe")),
        entry("Ideas/A.md", metadata = tags("recipe/idea")),
        entry("Ideas/B.md", metadata = tags("recipe/idea")),
        entry("Ideas/C.md", metadata = tags("recipe/idea")),
        entry("Recipe one.md", metadata = tags("recipe")),
        entry("Recipe two.md", metadata = tags("recipe")),
        entry("Recipe three.md", metadata = tags("recipe"))
    )

    // The folder of the new note made from [template], with the new notes' folder set to [newNotes].
    private suspend fun folderOf(template: String, newNotes: String? = null): String? {
        val context = ToolContext(
            VAULT,
            notes,
            "make a note for my new dish from the recipe template",
            null,
            newNotes = newNotes,
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf("the recipe template"))
        )

        ChangeTools.createNote.run(
            ToolCall(
                ChangeTools.createNote.name,
                mapOf("title" to "Pupusas", "template" to template)
            ),
            context
        )

        return context.work.changes
            .singleOrNull()
            ?.get(ActionField.FOLDER)
    }

    // Baking and Cooking tie, two notes each: the first by path. Not the templates' folders, the root, nor the notes
    // whose tag is only nested under the template's, though each holds more.
    @Test
    fun `a note from a template goes where the notes with its tags are, the folder set for new notes first`() =
        runTest {
            assertEquals(
                listOf("Baking", null, "Inbox"),
                listOf(
                    folderOf("Templates/Recipe"),
                    folderOf("Templates/Blank"),
                    folderOf("Templates/Recipe", "Inbox")
                )
            )
        }

    // The folder of the note written from [sources] with write_note.
    private suspend fun writtenFolderOf(sources: List<String>): String? {
        val context = ToolContext(
            VAULT,
            notes,
            "write a note for my new dish, use the recipe template",
            null
        )

        val call = ToolCall(
            ChangeTools.writeNote.name,
            mapOf(
                "title" to "Pupusas",
                "notes" to sources.joinToString("\n"),
                "text" to "A recipe for pupusas."
            )
        )

        ChangeTools.writeNote.run(call, context)

        return context.work.changes
            .singleOrNull()
            ?.get(ActionField.FOLDER)
    }

    // Suite3 2 and held-out 20 (2026-12-11): write_note from the meeting template and other notes went to the root.
    // Written from no template, from two, or from one without tags, the folder is not chosen here.
    @Test
    fun `a note written from a template and other notes goes where the notes with its tags are`() = runTest {
        assertEquals(
            listOf("Baking", "Baking", null, null, null),
            listOf(
                writtenFolderOf(listOf("Templates/Recipe", "Ideas/A")),
                writtenFolderOf(listOf("Templates/Recipe", "Templates/Recipe", "Ideas/A")),
                writtenFolderOf(listOf("Ideas/A", "Ideas/B")),
                writtenFolderOf(listOf("Templates/Recipe", "Templates/Blank")),
                writtenFolderOf(listOf("Templates/Blank", "Ideas/A"))
            )
        )
    }
}
