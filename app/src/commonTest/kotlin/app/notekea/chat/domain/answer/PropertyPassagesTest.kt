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
            "Places/Café Łódź.md",
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        "rating",
                        PropertyValue.Number("4")
                    )
                )
            )
        )

        assertEquals(
            listOf(
                listOf("Café Łódź — rating: 4"),
                listOf("Café Łódź — rating: 4")
            ),
            listOf("how did I rate the cafe?", "what about lodz?").map { question ->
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
            "Books/Dune.md",
            metadata = NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        "finished",
                        PropertyValue.Checkbox(true)
                    )
                )
            )
        )

        assertEquals(
            listOf(listOf("Dune — finished: true"), emptyList()),
            listOf(setOf(dune.file.path), emptySet()).map { found ->
                PropertyPassages
                    .of(question = "¿cuántas novelas acabé?", notes = listOf(dune), found = found)
                    .map { it.text }
            }
        )
    }

    // A list of Spanish and English words told what a question names: in German, eight notes with "über" in their name
    // left out the one asked for.
    @Test
    fun `a word many notes have never leaves out the note the question names, in any language`() {
        val titles = (1..9).map { "Notizen über Buch $it" } + "Bienen"

        val notes = titles.map { title ->
            entry(
                "$title.md",
                metadata = NoteMetadata.NONE.copy(
                    properties = listOf(NoteProperty("stern", PropertyValue.Number("4")))
                )
            )
        }

        assertEquals(
            "Bienen — stern: 4",
            PropertyPassages
                .of(question = "was weiß ich über Bienen?", notes = notes, found = emptySet())
                .first()
                .text
        )
    }
}
