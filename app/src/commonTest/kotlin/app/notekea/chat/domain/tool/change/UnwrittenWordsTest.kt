package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A property every note of the step already has is theirs, never a word the model chose (third held-out batch 4). */
class UnwrittenWordsTest {
    private val rated = NoteMetadata.NONE.copy(
        properties = listOf(
            NoteProperty(
                key = "rating",
                value = PropertyValue.Number(text = "4")
            )
        )
    )

    private fun contextOf(): ToolContext = ToolContext(
        vaultPath = VAULT,
        notes = listOf(
            entry(path = "Books/Sapiens.md", metadata = rated),
            entry(path = "Books/Dune.md")
        ),
        task = "ponle 5 estrellas a sapiens y a dune",
        openNote = null
    )

    @Test
    fun `a property the note has is set though the task calls it otherwise, one it has not is asked`() =
        runTest {
            val notes = listOf("Books/Sapiens", "Books/Dune")

            val added = notes.map { note ->
                ChangeTools
                    .setProperty
                    .run(
                        call = ToolCall(
                            name = "set_property",
                            arguments = mapOf("notes" to note, "property" to "rating", "value" to "5")
                        ),
                        context = contextOf()
                    )
                    .forModel
                    .startsWith(prefix = "set_property: added")
            }

            assertEquals(
                expected = listOf(true, false),
                actual = added
            )
        }

    // The review of 2026-12-11: "rating" beside a note's "Rating" was added as a second key, the old value kept.
    @Test
    fun `a property spelt otherwise than the note spells it is asked, never a second key`() =
        runTest {
            val capital = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "Rating",
                        value = PropertyValue.Number(text = "4")
                    )
                )
            )

            val context = ToolContext(
                vaultPath = VAULT,
                notes = listOf(entry(path = "Books/Sapiens.md", metadata = capital)),
                task = "ponle 5 estrellas a sapiens",
                openNote = null
            )

            val said = ChangeTools
                .setProperty
                .run(
                    call = ToolCall(
                        name = "set_property",
                        arguments = mapOf("notes" to "Books/Sapiens", "property" to "rating", "value" to "5")
                    ),
                    context = context
                )
                .forModel

            assertEquals(
                expected = false,
                actual = said.startsWith(prefix = "set_property: added")
            )
        }
}
