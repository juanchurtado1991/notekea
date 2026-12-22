package app.notekea.core.notes.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** Editing one property rewrites only its lines, in the style it already had. */
class FrontmatterPatchTest {
    private val patch = FrontmatterPatch()
    private val header =
        "\uFEFF---\r\n# kept\r\ntitle: 'Old'\r\ntags: [a, b]\r\naliases:\r\n    - One\r\ndone: false\r\n---\r\n"

    @Test
    fun `a value keeps the property's quotes, list style and indentation, and the rest stays byte for byte`() {
        assertEquals(
            listOf(
                "\uFEFF---\r\n# kept\r\ntitle: 'It''s new'\r\ntags: [a, b]\r\naliases:\r\n    - One\r\ndone: false\r\n---\r\n",
                "\uFEFF---\r\n# kept\r\ntitle: 'Old'\r\ntags: [a, \"b: c\"]\r\naliases:\r\n    - One\r\ndone: false\r\n---\r\n",
                "\uFEFF---\r\n# kept\r\ntitle: 'Old'\r\ntags: [a, b]\r\naliases:\r\n    - One\r\n    - Two\r\ndone: false\r\n---\r\n",
                "\uFEFF---\r\n# kept\r\ntitle: 'Old'\r\ntags: [a, b]\r\naliases:\r\n    - One\r\ndone: true\r\n---\r\n"
            ),
            listOf(
                patch.set(
                    header,
                    "title",
                    PropertyValue.Text("It's new")
                ),
                patch.set(
                    header,
                    "tags",
                    PropertyValue.Items(listOf("a", "b: c"))
                ),
                patch.set(
                    header,
                    "aliases",
                    PropertyValue.Items(listOf("One", "Two"))
                ),
                patch.set(
                    header,
                    "done",
                    PropertyValue.Checkbox(true)
                )
            )
        )
    }

    @Test
    fun `values that would read back as another type are quoted, and plain text is not`() {
        val plain = "---\nstatus: draft\n---\n"

        assertEquals(
            listOf(
                "\"true\"",
                "\"42\"",
                "\"2026-10-27\"",
                "\"#tag\"",
                "in progress",
                "2026-10-27",
                "7"
            ),
            listOf(
                PropertyValue.Text("true"),
                PropertyValue.Text("42"),
                PropertyValue.Text("2026-10-27"),
                PropertyValue.Text("#tag"),
                PropertyValue.Text("in progress"),
                PropertyValue.Date(
                    CalendarDate(2026, 10, 27)
                ),
                PropertyValue.Number("7")
            ).map {
                patch
                    .set(header = plain, key = "status", value = it)
                    .lines()[1]
                    .removePrefix("status: ")
            }
        )
    }

    @Test
    fun `a property is added, renamed and removed, and the last one takes the frontmatter along`() {
        val added = patch.add(
            "",
            "status",
            PropertyValue.Text("draft")
        )

        val more = patch.add(
            added,
            "tags",
            PropertyValue.Items(listOf("work"))
        )

        val renamed = patch.rename(more, "status", "state")

        assertEquals(
            listOf(
                "---\nstatus: draft\n---\n",
                "---\nstatus: draft\ntags:\n  - work\n---\n",
                "---\nstate: draft\ntags:\n  - work\n---\n",
                "---\ntags:\n  - work\n---\n",
                ""
            ),
            listOf(
                added,
                more,
                renamed,
                patch.remove(renamed, "state"),
                patch.remove(
                    patch.remove(renamed, "state"),
                    "tags"
                )
            )
        )
    }

    @Test
    fun `an item with a comma added to an inline list is quoted, or it would read as two`() {
        val header = "---\nauthors: [\"Smith, John\", JS]\n---\n"

        assertEquals(
            "---\nauthors: [\"Smith, John\", JS, \"Doe, Jane\"]\n---\n",
            patch.set(
                header,
                "authors",
                PropertyValue.Items(listOf("Smith, John", "JS", "Doe, Jane"))
            )
        )
    }

    // Bug hunt A2: an item added to a quoted scalar wrote `tags: "work", "x"`, which is no YAML.
    @Test
    fun `a value on the key's line becomes an inline list once it has two items, unless it is plain tags`() {
        val values = listOf(
            "tags: \"work\"" to listOf("work", "x"),
            "author: Ana" to listOf("Ana", "Bob"),
            "tags: work" to listOf("work", "x")
        )

        assertEquals(
            listOf(
                "tags: [\"work\", \"x\"]",
                "author: [Ana, Bob]",
                "tags: work, x"
            ),
            values.map { (line, items) ->
                val key = line.substringBefore(":")

                patch
                    .set(
                        header = "---\n$line\n---\n",
                        key = key,
                        value = PropertyValue.Items(items)
                    ).lines()[1]
            }
        )
    }

    // Bug hunt D10: editing a property dropped the comment at the end of its line.
    @Test
    fun `a comment at the end of a property's line stays when its value is edited`() {
        val header = "---\nstatus: draft # for now\ntags: [a] # mine\n---\n"

        val edited = patch.set(
            patch.set(
                header,
                "status",
                PropertyValue.Text("done")
            ),
            "tags",
            PropertyValue.Items(listOf("a", "b"))
        )

        assertEquals(
            "---\nstatus: done # for now\ntags: [a, b] # mine\n---\n",
            edited
        )
    }

    // Seen on a blind evaluation vault (2026-11-17): writing back the value a property already has rewrote
    // `record: off` as `record: "off"`, a frontmatter changed though nothing in it did.
    @Test
    fun `a value set as it already is keeps the property as written, unquoted words included`() {
        val written = "---\nrecord: off\nstatus: yes\n---\n"
        val reader = FrontmatterReader()

        val properties = (reader.read(header = written) as FrontmatterContent.Properties).properties

        assertEquals(
            listOf(written, written),
            properties.map { patch.set(written, it.key, it.value) }
        )
    }

    // The code review of 2026-12-11: an item with brackets was written bare in an inline list, no YAML.
    @Test
    fun `an item with brackets or braces added to an inline list is quoted`() {
        val header = "---\nrelated: [a]\n---\n"

        assertEquals(
            "---\nrelated: [a, \"see [[Note]]\", \"{x}\"]\n---\n",
            patch.set(
                header,
                "related",
                PropertyValue.Items(listOf("a", "see [[Note]]", "{x}"))
            )
        )
    }

    // The code review of 2026-12-11: a note with a byte order mark and no frontmatter lost the mark.
    @Test
    fun `a property added to a note with a byte order mark and no frontmatter keeps the mark`() {
        assertEquals(
            "\uFEFF---\nstatus: draft\n---\n",
            patch.add(
                "\uFEFF",
                "status",
                PropertyValue.Text("draft")
            )
        )
    }
}
