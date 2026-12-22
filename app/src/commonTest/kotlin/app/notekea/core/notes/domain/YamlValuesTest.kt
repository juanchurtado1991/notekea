package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.YamlValues
import kotlin.test.Test
import kotlin.test.assertEquals

class YamlValuesTest {
    @Test
    fun `a text ending in a colon is quoted, since YAML reads it as a key`() {
        assertEquals(
            "\"Note:\"",
            YamlValues.written("Note:")
        )
    }

    @Test
    fun `double quotes undo their escapes, in one pass`() {
        assertEquals(
            listOf(
                "a\nb",
                "tab\there",
                "say \"hi\"",
                "C:\\new",
                "\u00E9",
                "\uD83D\uDE00",
                "\\q"
            ),
            listOf(
                "\"a\\nb\"",
                "\"tab\\there\"",
                "\"say \\\"hi\\\"\"",
                "\"C:\\\\new\"",
                "\"\\xE9\"",
                "\"\\U0001F600\"",
                "\"\\q\""
            ).map { YamlValues.unquoted(it) }
        )
    }

    @Test
    fun `single quotes hold no escapes`() {
        assertEquals(
            "a\\nb's",
            YamlValues.unquoted("'a\\nb''s'")
        )
    }

    @Test
    fun `what is read from double quotes is written back the same`() {
        val written = listOf("\"a\\nb\"", "\"tab\\there\"", "\"C:\\\\new\"", "\"bell\\x07\"")

        assertEquals(
            written,
            written.map {
                YamlValues.written(
                    YamlValues.unquoted(it),
                    '"'
                )
            }
        )
    }

    @Test
    fun `a line break needs double quotes, even in a property that had single ones`() {
        assertEquals(
            listOf("\"a\\nb\"", "\"a\\nb\""),
            listOf(
                YamlValues.written("a\nb"),
                YamlValues.written("a\nb", '\'')
            )
        )
    }

    @Test
    fun `a comma inside quotes does not split a list, a quote in the middle of an item opens nothing`() {
        assertEquals(
            listOf(
                listOf("Smith, John", "JS"),
                listOf("it's, ok", "b"),
                listOf("say \", hi", "b"),
                listOf("it's", "ok"),
                listOf("Smith, John", "JS")
            ),
            listOf(
                YamlValues.inlineItems("[\"Smith, John\", JS]"),
                YamlValues.inlineItems("['it''s, ok', b]"),
                YamlValues.inlineItems("[\"say \\\", hi\", b]"),
                YamlValues.inlineItems("[it's, ok, ]"),
                YamlValues.scalarItems("'Smith, John', JS")
            )
        )
    }

    @Test
    fun `the items of an inline list are found as written, quotes included`() {
        val block = FrontmatterBlocks.Block(
            listOf("authors: [\"Smith, John\", JS]"),
            "authors"
        )

        assertEquals(
            mapOf("Smith, John" to "\"Smith, John\"", "JS" to "JS"),
            YamlValues.writtenItems(block)
        )
    }

    // The code review of 2026-12-11: a backslash before a quote was taken for an escape in single quotes and after
    // an escaped backslash, so the quote never closed and the comment stayed in the value.
    @Test
    fun `a comment after a value that ends in a backslash is cut`() {
        assertEquals(
            listOf("'C:\\'", "\"C:\\\\\"", "\"say \\\"hi\\\" # not one\""),
            listOf(
                "'C:\\' # home",
                "\"C:\\\\\" # home",
                "\"say \\\"hi\\\" # not one\" # one"
            ).map { YamlValues.withoutComment(it) }
        )
    }
}
