package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.files.NoteFixtures.tags
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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

    private suspend fun folderOf(template: String, newNotes: String? = null): String? {
        val context = ToolContext(
            VAULT,
            notes,
            TurnTask("make a note for my new dish from the recipe template"),
            null,
            newNotes = newNotes,
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf("the recipe template"))
        )

        ChangeTools.createNote.run(
            ToolCall(ChangeTools.createNote.name, mapOf("title" to "Pupusas", "template" to template)),
            context
        )

        return context.work.changes
            .singleOrNull()
            ?.get(ActionField.FOLDER)
    }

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

    @Test
    fun `a note written again with no folder keeps the one of its card, the vault itself too`() = runTest {
        suspend fun folderOf(title: String, onCard: RelativePath?): String? {
            val context = ToolContext(
                VAULT,
                notes,
                TurnTask("make the note $title longer"),
                RelativePath("Ideas/A.md"),
                newNotes = "Inbox",
                waiting = listOf(ActionStep(ActionKind.CREATE_NOTE, title = "Pupusas", folder = onCard))
            )

            ChangeTools.createNote.run(ToolCall(ChangeTools.createNote.name, mapOf("title" to title)), context)

            return CheckPlanUseCase()(context.work.changes, notes, context.openNote)
                .valueOrNull()
                ?.single()
                ?.folder
                ?.value
                ?.lowercase()
        }

        val cooking = RelativePath("Cooking")

        assertEquals(
            listOf("cooking", "", "inbox", "inbox"),
            listOf(
                folderOf("Pupusas", cooking),
                folderOf("Pupusas", RelativePath.ROOT),
                folderOf("Pupusas", null),
                folderOf("Tamales", cooking)
            )
        )
    }

    private suspend fun writtenFolderOf(sources: List<String>): String? {
        val context = ToolContext(
            VAULT,
            notes,
            TurnTask("write a note for my new dish, use the recipe template"),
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

    // Baking and Cooking tie, so the first by path wins; templates' folders, the root and nested tags do not count.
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
