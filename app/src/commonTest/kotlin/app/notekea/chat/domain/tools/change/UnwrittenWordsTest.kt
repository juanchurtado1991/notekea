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

/** A property every note of the step already has is theirs, never a word the model chose (third held-out batch 4). */
class UnwrittenWordsTest {
    private val rated = NoteMetadata.NONE.copy(
        properties = listOf(
            NoteProperty(
                "rating",
                PropertyValue.Number("4")
            )
        )
    )

    private fun contextOf(
        task: String = "ponle 5 estrellas a sapiens y a dune"
    ): ToolContext = ToolContext(
        VAULT,
        listOf(
            entry("Books/Sapiens.md", metadata = rated),
            entry("Books/Dune.md")
        ),
        task,
        null
    )

    @Test
    fun `a property the note has is set though the task calls it otherwise, one it has not is asked`() = runTest {
        val notes = listOf("Books/Sapiens", "Books/Dune")

        val added = notes.map { note ->
            ChangeTools
                .setProperty
                .run(
                    call = ToolCall(
                        "set_property",
                        mapOf("notes" to note, "property" to "rating", "value" to "5")
                    ),
                    context = contextOf()
                ).forModel
                .startsWith("set_property: added")
        }

        assertEquals(
            listOf(true, false),
            added
        )
    }

    // "I finished reading Sapiens, mark it" (practice, 2026-12-16): "read" was taken as written, being in "reading".
    @Test
    fun `a property written only inside another word is held, told with the ones the note has`() = runTest {
        val said = listOf("I finished reading Sapiens, mark it", "set read on Sapiens").map { task ->
            ChangeTools
                .setProperty
                .run(
                    ToolCall(
                        "set_property",
                        mapOf("notes" to "Sapiens", "property" to "read", "value" to "true")
                    ),
                    contextOf(task)
                ).forModel
        }

        assertEquals(
            listOf(false to true, true to false),
            said.map {
                it.startsWith(prefix = "set_property: added") to ("The notes have rating" in it)
            }
        )
    }

    // The review of 2026-12-11: "rating" beside a note's "Rating" was added as a second key, the old value kept.
    @Test
    fun `a property spelt otherwise than the note spells it is asked, never a second key`() = runTest {
        val capital = NoteMetadata.NONE.copy(
            properties = listOf(
                NoteProperty(
                    "Rating",
                    PropertyValue.Number("4")
                )
            )
        )

        val context = ToolContext(
            VAULT,
            listOf(entry("Books/Sapiens.md", metadata = capital)),
            "ponle 5 estrellas a sapiens",
            null
        )

        val said = ChangeTools
            .setProperty
            .run(
                ToolCall(
                    "set_property",
                    mapOf("notes" to "Books/Sapiens", "property" to "rating", "value" to "5")
                ),
                context
            ).forModel

        assertEquals(
            false,
            said.startsWith("set_property: added")
        )
    }
}
