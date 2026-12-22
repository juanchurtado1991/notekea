package app.notekea.editor.domain

import app.notekea.core.notes.domain.NoteDocument
import kotlin.test.Test
import kotlin.test.assertEquals

class EmbeddedNoteTextTest {
    private val embeddedNoteText = EmbeddedNoteText()
    private val note =
        """
        ---
        tags: [recipe]
        ---
        # Arepas

        Corn cakes.

        ## Dough

        Corn flour.

        ### Resting

        Ten minutes.

        ## Filling

        Cheese.
        """.trimIndent()

    @Test
    fun `a whole note is shown without its frontmatter, a section down to the next heading of its level`() {
        assertEquals(
            listOf(
                note.substringAfter(delimiter = "---\n").substringAfter("---\n"),
                "## Dough\n\nCorn flour.\n\n### Resting\n\nTen minutes.",
                "### Resting\n\nTen minutes."
            ),
            listOf("Arepas", "Arepas#dough", "Arepas#Resting").map {
                embeddedNoteText.of(note, it)
            }
        )
    }

    @Test
    fun `a heading or block the note does not have shows nothing`() {
        assertEquals(
            listOf(null, null, null),
            listOf("Arepas#Sauce", "Arepas#^abc123", "Arepas#^").map {
                embeddedNoteText.of(note, it)
            }
        )
    }

    @Test
    fun `a block is its list item, its paragraph, or the block above a marker on its own line, without the marker`() {
        val text = "Intro line\nSecond line of it ^para\n\n- First\n- Buy flour ^item\n- Last\n\n" +
            "| A | B |\n|---|---|\n| 1 | 2 |\n^table\n"

        assertEquals(
            listOf(
                "Intro line\nSecond line of it",
                "- Buy flour",
                "| A | B |\n|---|---|\n| 1 | 2 |"
            ),
            listOf("Note#^para", "Note#^item", "Note#^table").map {
                embeddedNoteText.of(text, it)
            }
        )
    }

    // The code review of 2026-11-22: an id under a blank line, as Obsidian writes it for a table, named no block.
    @Test
    fun `a marker on its own line names the block above it across one blank line, never across two`() {
        val text = "| A | B |\n|---|---|\n| 1 | 2 |\n\n^table\n\n> Quoted\n> twice\n\n^quote\n\n" +
            "Far.\n\n\n^far\n"

        assertEquals(
            listOf(
                "| A | B |\n|---|---|\n| 1 | 2 |",
                "> Quoted\n> twice",
                null
            ),
            listOf("Note#^table", "Note#^quote", "Note#^far").map {
                embeddedNoteText.of(text, it)
            }
        )
    }

    @Test
    fun `a line of a code block is not a heading, neither where the section starts nor where it ends`() {
        val text = "```\n# Setup\n```\n\n# Setup\n\n```bash\n# comment\nrun\n```\n\nAfter.\n\n# Next\n"

        assertEquals(
            "# Setup\n\n```bash\n# comment\nrun\n```\n\nAfter.",
            embeddedNoteText.of(text, "Note#Setup")
        )
    }

    @Test
    fun `the frontmatter is what NoteDocument says it is`() {
        assertEquals(
            listOf("Body", "---\nfoo\n---bar\nBody", "Body", "Body"),
            listOf(
                "---\n---\nBody",
                "---\nfoo\n---bar\nBody",
                "\uFEFF---\ntags: a\n---\nBody",
                "\uFEFFBody"
            ).map { embeddedNoteText.of(it, "Note") }
        )
    }

    @Test
    fun `a section of a note with Windows line breaks reads as any other`() {
        assertEquals(
            "# One\n\nText.",
            embeddedNoteText.of(
                "---\r\na: b\r\n---\r\n# One\r\n\r\nText.\r\n",
                "Note#One"
            )
        )
    }

    @Test
    fun `a path of headings is walked in order, each one under the one before`() {
        val text = "# First\n## Child\nWrong.\n# Parent\n## Other\n### Child\nRight.\n# Last\n## Grandchild\n"

        assertEquals(
            listOf("### Child\nRight.", "## Child\nWrong.", null, null),
            listOf("Parent#Child", "Child", "Parent#Grandchild", "Parent#Other#Nope").map {
                embeddedNoteText.of(text, "Note#$it")
            }
        )
    }

    @Test
    fun `a heading is found whatever the punctuation and spaces, on either side`() {
        val text = "## Foo: Bar\nOne.\n## A, b  & c?\nTwo.\n## Well-known\nThree.\n"

        assertEquals(
            listOf(
                "## Foo: Bar\nOne.",
                "## Foo: Bar\nOne.",
                "## A, b  & c?\nTwo.",
                "## Well-known\nThree.",
                null
            ),
            listOf("Foo Bar", "foo:   bar", "a b c", "Well-known", "Well known").map {
                embeddedNoteText.of(text, "Note#$it")
            }
        )
    }

    @Test
    fun `a block id on a list item inside a quote names that item alone`() {
        assertEquals(
            "> - second",
            embeddedNoteText.of(
                "> - first\n> - second ^two\n",
                "Note#^two"
            )
        )
    }
}
