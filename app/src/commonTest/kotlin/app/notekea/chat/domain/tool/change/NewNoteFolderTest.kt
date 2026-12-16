package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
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
            newNotes = newNotes,
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf("the recipe template"))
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

    // The folder of the note written from [sources] with write_note.
    private suspend fun writtenFolderOf(sources: List<String>): String? {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = notes,
            task = "write a note for my new dish, use the recipe template",
            openNote = null
        )

        val call = ToolCall(
            name = ChangeTools.writeNote.name,
            arguments = mapOf(
                "title" to "Pupusas",
                "notes" to sources.joinToString(separator = "\n"),
                "text" to "A recipe for pupusas."
            )
        )

        ChangeTools.writeNote.run(call = call, context = context)

        return context.work.changes.singleOrNull()?.get(field = ActionField.FOLDER)
    }

    // Suite3 2 and held-out 20 (2026-12-11): write_note from the meeting template and other notes went to the root.
    // Written from no template, from two, or from one without tags, the folder is not chosen here.
    @Test
    fun `a note written from a template and other notes goes where the notes with its tags are`() =
        runTest {
            assertEquals(
                expected = listOf("Baking", "Baking", null, null, null),
                actual = listOf(
                    writtenFolderOf(sources = listOf("Templates/Recipe", "Ideas/A")),
                    writtenFolderOf(sources = listOf("Templates/Recipe", "Templates/Recipe", "Ideas/A")),
                    writtenFolderOf(sources = listOf("Ideas/A", "Ideas/B")),
                    writtenFolderOf(sources = listOf("Templates/Recipe", "Templates/Blank")),
                    writtenFolderOf(sources = listOf("Templates/Blank", "Ideas/A"))
                )
            )
        }
}
