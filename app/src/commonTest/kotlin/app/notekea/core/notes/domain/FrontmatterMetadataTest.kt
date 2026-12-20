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
            expected = NoteMetadata(
                tags = listOf("product", "pricing plans"),
                aliases = listOf("Prices", "Café prices"),
                title = "Pricing ideas"
            ),
            actual = parse(yaml = yaml)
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
            expected = NoteMetadata(
                tags = listOf("recipe", "venezuelan", "dinner"),
                aliases = listOf("Arepa", "Arepas reina"),
                title = null
            ),
            actual = parse(yaml = yaml)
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
            expected = NoteMetadata(
                tags = listOf("product"),
                aliases = listOf("Prices"),
                title = "Pricing ideas"
            ),
            actual = parse(yaml = yaml)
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
            expected = NoteMetadata(tags = listOf("garden"), aliases = emptyList(), title = "2026"),
            actual = parse(yaml = yaml)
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

        assertEquals(expected = NoteMetadata.NONE, actual = parse(yaml = yaml))

        assertEquals(
            expected = "Kept",
            actual = parse(yaml = "tags: {a: b}\ntitle: Kept").title
        )
    }

    @Test
    fun `duplicates and empty entries are dropped`() {
        assertEquals(
            expected = listOf("a", "b"),
            actual = parse(yaml = "tags: [a, \"#a\", \"\", b, a]").tags
        )
    }

    @Test
    fun `a comment, a null and items written at the key's own indent are read as YAML reads them`() {
        val yaml = "tags: #recipe\naliases:\n- Arepa\n-\n- \"Arepas, reina\"\ntitle: ~"

        assertEquals(
            expected = NoteMetadata(
                tags = emptyList(),
                aliases = listOf("Arepa", "Arepas, reina"),
                title = null
            ),
            actual = parse(yaml = yaml)
        )
    }

    private fun parse(yaml: String): NoteMetadata = reader.metadataOf(header = "---\n$yaml\n---\n")

    @Test
    fun `a frontmatter closes at its second delimiter line, after a byte order mark too`() {
        assertEquals(
            expected = listOf(2, 1, null, null),
            actual = listOf(
                listOf("---", "tags: a", "---  ", "Body"),
                listOf("\uFEFF---", "---"),
                listOf("---", "never closed"),
                listOf(" ---", "---")
            ).map { FrontmatterBlocks.closingLineOf(lines = it) }
        )
    }
}
