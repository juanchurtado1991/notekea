package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.FrontmatterMerge
import kotlin.test.Test
import kotlin.test.assertEquals

/** A template's properties merged into a note's, as Obsidian merges them. */
class FrontmatterMergeTest {
    private val merge = FrontmatterMerge()

    @Test
    fun `missing properties are added, existing ones keep their value, and lists gain the items they lack`() {
        val note = "---\nstatus: draft\ntags: [work, idea]\naliases:\n  - Plan\n---\n"

        val template = "---\nstatus: todo\ntype: meeting\ntags:\n  - meeting\n  - work\naliases: Plan\n---\n"

        assertEquals(
            "---\nstatus: draft\ntags:\n  - work\n  - idea\n  - meeting\naliases:\n  - Plan\n" +
                "type: meeting\n---\n",
            merge.merge(note, template)
        )
    }

    @Test
    fun `a note without properties takes the template's, and a template without any leaves the note as it is`() {
        val properties = "---\ntags: meeting\n---\n"

        assertEquals(
            listOf(properties, properties, ""),
            listOf(
                merge.merge("", properties),
                merge.merge(properties, ""),
                merge.merge("", "")
            )
        )
    }

    @Test
    fun `the note's line breaks, byte order mark, comments and nested values are kept`() {
        val note = "\uFEFF---\r\n# kept\r\nauthor:\r\n  name: Ana\r\n---\r\n"
        val template = "---\nauthor:\n  name: Template\nproject: Notekea\n---\n"

        assertEquals(
            "\uFEFF---\r\n# kept\r\nauthor:\r\n  name: Ana\r\nproject: Notekea\r\n---\r\n",
            merge.merge(note, template)
        )
    }

    @Test
    fun `a list that gains items keeps each one as written, and a new one is quoted when YAML needs it`() {
        val note = "---\ntags:\n  - \"Foo: bar\"\n  - \"#a\"\n  - 'old'\n---\n"
        val template = "---\ntags:\n  - \"New: one\"\n  - \"#b\"\n  - old\n---\n"

        assertEquals(
            "---\ntags:\n  - \"Foo: bar\"\n  - \"#a\"\n  - 'old'\n  - \"New: one\"\n  - \"#b\"\n---\n",
            merge.merge(note, template)
        )
    }

    @Test
    fun `a list property the note holds as a nested value or text stays as it is`() {
        val nested = "---\ntags:\n  group: work\n---\n"
        val text = "---\naliases: |\n  first\n  second\n---\n"
        val template = "---\ntags:\n  - meeting\naliases:\n  - Plan\n---\n"

        assertEquals(
            listOf(
                "---\ntags:\n  group: work\naliases:\n  - Plan\n---\n",
                "---\naliases: |\n  first\n  second\ntags:\n  - meeting\n---\n"
            ),
            listOf(
                merge.merge(nested, template),
                merge.merge(text, template)
            )
        )
    }

    // The code review of 2026-12-11: a note with a byte order mark and no frontmatter lost the mark.
    @Test
    fun `a note with a byte order mark and no frontmatter keeps the mark before the template's`() {
        val template = "---\ntags: meeting\n---\n"

        assertEquals(
            "\uFEFF$template",
            merge.merge("\uFEFF", template)
        )
    }

    @Test
    fun `a property the note has under another of its names is that one, never a second one nobody reads`() {
        val template = "---\ntags: [meeting]\naliases: [Weekly]\nstatus: todo\n---\n"

        assertEquals(
            listOf(
                "---\ntag:\n  - work\n  - meeting\nalias:\n  - Plan\n  - Weekly\nStatus: draft\n---\n",
                "---\nTags:\n  - work\n  - meeting\nAliases:\n  - Plan\n  - Weekly\nSTATUS: draft\n---\n"
            ),
            listOf(
                "---\ntag: work\nalias: Plan\nStatus: draft\n---\n",
                "---\nTags: work\nAliases: Plan\nSTATUS: draft\n---\n"
            ).map { merge.merge(it, template) }
        )
    }
}
