package app.notekea.core.notes.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.YamlValues
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note's frontmatter read as typed properties, as Obsidian types them. */
class FrontmatterReaderTest {
    private val reader = FrontmatterReader()

    @Test
    fun `each property gets the type its text shows`() {
        val header = TYPED_HEADER

        assertEquals(
            FrontmatterContent.Properties(
                listOf(
                    NoteProperty(
                        "title",
                        PropertyValue.Text("Pricing: ideas")
                    ),
                    NoteProperty(
                        "status",
                        PropertyValue.Text("draft")
                    ),
                    NoteProperty(
                        "done",
                        PropertyValue.Checkbox(true)
                    ),
                    NoteProperty(
                        "rating",
                        PropertyValue.Number("4.5")
                    ),
                    NoteProperty(
                        "due",
                        PropertyValue.Date(CalendarDate(2026, 10, 27))
                    ),
                    NoteProperty(
                        "tags",
                        PropertyValue.Items(listOf("work", "idea"))
                    ),
                    NoteProperty(
                        "aliases",
                        PropertyValue.Items(listOf("Plan", "The plan"))
                    ),
                    NoteProperty(
                        "cssclasses",
                        PropertyValue.Items(listOf("wide", "dark"))
                    ),
                    NoteProperty(
                        "author",
                        PropertyValue.Other("author:\n  name: Ana")
                    ),
                    NoteProperty(
                        "summary",
                        PropertyValue.Other("summary: |\n  Two lines")
                    ),
                    NoteProperty(
                        "empty",
                        PropertyValue.Text("")
                    )
                )
            ),
            reader.read(header)
        )
    }

    // The code review of 2026-11-13: "rating: 4 # of 5" was the text "4 # of 5", no number.
    @Test
    fun `a comment after a value is no part of it, a hash inside quotes or at its start is`() {
        val values = listOf("4 # of 5", "true   # for now", "\"Issue #12\" # the ticket", "#inbox", "C#")

        assertEquals(
            listOf("4", "true", "\"Issue #12\"", "#inbox", "C#"),
            values.map { YamlValues.withoutComment(it) }
        )
    }

    // Bug hunt S7: the apostrophe in "Don't" opened a quote, so the comment after it stayed in the value.
    @Test
    fun `an apostrophe inside a value opens no quote, one at its start or in a list item does`() {
        val values = listOf(
            "Don't stop # note",
            "O'Brien # the author",
            "'it # is' # quoted",
            "'it''s # one' # quoted",
            "[a, 'b # c'] # list"
        )

        assertEquals(
            listOf("Don't stop", "O'Brien", "'it # is'", "'it''s # one'", "[a, 'b # c']"),
            values.map { YamlValues.withoutComment(it) }
        )
    }

    // Bug hunt S6: a comment line under a property turned its value into an unreadable one.
    @Test
    fun `a comment line under a property leaves its value as it is`() {
        val content = reader.read("---\nstatus: draft\n# kept for later\nrating: 4\n  # five\n---\n")

        assertEquals(
            FrontmatterContent.Properties(
                listOf(
                    NoteProperty(
                        "status",
                        PropertyValue.Text("draft")
                    ),
                    NoteProperty(
                        "rating",
                        PropertyValue.Number("4")
                    )
                )
            ),
            content
        )
    }

    @Test
    fun `no frontmatter, a stray line and a repeated key are told apart`() {
        assertEquals(
            listOf(
                FrontmatterContent.None,
                FrontmatterContent.Invalid(2),
                FrontmatterContent.Invalid(2),
                FrontmatterContent.Properties(emptyList())
            ),
            listOf(
                reader.read(""),
                reader.read("---\ntitle: A\nnot a property\n---\n"),
                reader.read("---\ntitle: A\ntitle: B\n---\n"),
                reader.read("---\n---\n")
            )
        )
    }

    companion object {
        private val TYPED_HEADER = """
            |---
            |# a comment
            |title: "Pricing: ideas"
            |status: draft
            |done: true
            |rating: 4.5
            |due: 2026-10-27
            |tags: [work, idea]
            |aliases:
            |  - Plan
            |  - 'The plan'
            |cssclasses: wide, dark
            |author:
            |  name: Ana
            |summary: |
            |  Two lines
            |empty:
            |---
            |
        """.trimMargin()
    }
}
