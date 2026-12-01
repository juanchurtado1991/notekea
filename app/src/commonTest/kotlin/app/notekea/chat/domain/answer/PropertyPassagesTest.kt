package app.notekea.chat.domain.answer

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** The properties of the notes a question names, found whatever the accents. */
class PropertyPassagesTest {
    // Bug hunt: the words were lowercased but kept their accents, so "cafe" never named "Café".
    @Test
    fun `a question names a note whatever the accents of its words`() {
        val cafe = entry(
            path = "Places/Café Łódź.md",
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "rating",
                        value = PropertyValue.Number(text = "4")
                    )
                )
            )
        )

        assertEquals(
            expected = listOf(
                listOf("Café Łódź — rating: 4"),
                listOf("Café Łódź — rating: 4")
            ),
            actual = listOf("how did I rate the cafe?", "what about lodz?").map { question ->
                PropertyPassages
                    .of(question = question, notes = listOf(cafe), found = emptySet())
                    .map { it.text }
            }
        )
    }

    // The code review of 2026-12-01: a question in another language than the vault's found the notes by a word list.
    @Test
    fun `the notes the index found for a question give their properties, the notes it names by no word too`() {
        val dune = entry(
            path = "Books/Dune.md",
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "finished",
                        value = PropertyValue.Checkbox(isChecked = true)
                    )
                )
            )
        )

        assertEquals(
            expected = listOf(listOf("Dune — finished: true"), emptyList()),
            actual = listOf(setOf(dune.file.path), emptySet()).map { found ->
                PropertyPassages
                    .of(question = "¿cuántas novelas acabé?", notes = listOf(dune), found = found)
                    .map { it.text }
            }
        )
    }
}
