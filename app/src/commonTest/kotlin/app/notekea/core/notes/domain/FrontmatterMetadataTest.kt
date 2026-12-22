package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names a note goes by, read from its frontmatter: tags, aliases and title, each key on its own. */
class FrontmatterMetadataTest {
    private val reader = FrontmatterReader()

    @Test
    fun `title, flow and block lists are read`() {
        val yaml =
            """
            title: Pricing ideas
            tags: [product, "pricing plans"]
            aliases:
              - Prices
              - Café prices
            """.trimIndent()

        assertEquals(
            NoteMetadata(
                listOf("product", "pricing plans"),
                listOf("Prices", "Café prices"),
                "Pricing ideas"
            ),
            parse(yaml)
        )
    }

    @Test
    fun `text values are split, hashes dropped and legacy singular keys read`() {
        val yaml =
            """
            tag: "#recipe, #venezuelan dinner"
            alias: Arepa, Arepas reina
            """.trimIndent()

        assertEquals(
            NoteMetadata(
                listOf("recipe", "venezuelan", "dinner"),
                listOf("Arepa", "Arepas reina"),
                null
            ),
            parse(yaml)
        )
    }

    // Bug hunt S5: a key written with a capital was ignored.
    @Test
    fun `keys are read whatever their case`() {
        val yaml =
            """
            Title: Pricing ideas
            TAGS: [product]
            Aliases:
              - Prices
            """.trimIndent()

        assertEquals(
            NoteMetadata(
                listOf("product"),
                listOf("Prices"),
                "Pricing ideas"
            ),
            parse(yaml)
        )
    }

    @Test
    fun `other keys of any shape do not get in the way, nor nested keys with the same name`() {
        val yaml =
            """
            created: 2026-10-18
            servings: 6
            source: {book: Cocina, page: 12}
            notes: |
              tags: not-a-tag
            tags:
              - garden
            title: 2026
            """.trimIndent()

        assertEquals(
            NoteMetadata(listOf("garden"), emptyList(), "2026"),
            parse(yaml)
        )
    }

    @Test
    fun `a value of the wrong shape is ignored without losing the other keys`() {
        val yaml =
            """
            tags: {a: b}
            aliases: [unclosed
            title: "   "
            """.trimIndent()

        assertEquals(NoteMetadata.NONE, parse(yaml))

        assertEquals(
            "Kept",
            parse("tags: {a: b}\ntitle: Kept").title
        )
    }

    @Test
    fun `duplicates and empty entries are dropped`() {
        assertEquals(
            listOf("a", "b"),
            parse("tags: [a, \"#a\", \"\", b, a]").tags
        )
    }

    @Test
    fun `a comment, a null and items written at the key's own indent are read as YAML reads them`() {
        val yaml = "tags: #recipe\naliases:\n- Arepa\n-\n- \"Arepas, reina\"\ntitle: ~"

        assertEquals(
            NoteMetadata(
                emptyList(),
                listOf("Arepa", "Arepas, reina"),
                null
            ),
            parse(yaml)
        )
    }

    private fun parse(yaml: String): NoteMetadata = reader.metadataOf("---\n$yaml\n---\n")

    @Test
    fun `a frontmatter closes at its second delimiter line, after a byte order mark too`() {
        assertEquals(
            listOf(2, 1, null, null),
            listOf(
                listOf("---", "tags: a", "---  ", "Body"),
                listOf("\uFEFF---", "---"),
                listOf("---", "never closed"),
                listOf(" ---", "---")
            ).map { FrontmatterBlocks.closingLineOf(it) }
        )
    }
}
