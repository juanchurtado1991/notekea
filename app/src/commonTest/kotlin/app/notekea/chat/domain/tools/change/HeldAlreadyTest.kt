package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A value or a tag the note has already is no change (the second fresh batch's follow-up, 2026-12-16). */
class HeldAlreadyTest {
    private val sapiens = entry(path = "Books/Sapiens.md").copy(
        metadata = NoteMetadata.NONE.copy(
            tags = listOf("history"),
            properties = listOf(
                NoteProperty(
                    key = "finished",
                    value = PropertyValue.Checkbox(isChecked = true)
                ),
                NoteProperty(
                    key = "rating",
                    value = PropertyValue.Number(text = "5")
                )
            )
        )
    )

    private suspend fun isAdded(tool: ChangeTool, arguments: Map<String, String>): Boolean {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(sapiens, entry(path = "Books/Dune.md")),
            task = "mark sapiens and dune finished true, rating 5 or rating 4, tag them history or favorite",
            openNote = null
        )

        tool.run(
            call = ToolCall(name = tool.name, arguments = arguments),
            context = context
        )

        return context.work.changes.isNotEmpty()
    }

    @Test
    fun `a property or a tag the notes hold is not added, another value, or one a note lacks, is`() =
        runTest {
            val values = listOf(
                Triple("Books/Sapiens", "finished", "true"),
                Triple("Books/Sapiens", "rating", "5"),
                Triple("Books/Sapiens", "rating", "4"),
                Triple("Books/Sapiens\nBooks/Dune", "finished", "true")
            ).map { (notes, property, value) ->
                isAdded(
                    tool = ChangeTools.setProperty,
                    arguments = mapOf("notes" to notes, "property" to property, "value" to value)
                )
            }

            val tags = listOf("history", "favorite").map { tag ->
                isAdded(
                    tool = ChangeTools.addTag,
                    arguments = mapOf("notes" to "Books/Sapiens", "tag" to tag)
                )
            }

            assertEquals(
                expected = listOf(false, false, true, true, false, true),
                actual = values + tags
            )
        }
}
