package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterMerge
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** The comment and blank lines under a property are not its lines, so setting, removing or merging it keeps them. */
class FrontmatterCommentLinesTest {
    private val patch = FrontmatterPatch()
    private val merge = FrontmatterMerge()

    @Test
    fun `the comment and blank lines under a property stay when it is set or removed`() {
        val header = "---\nstatus: draft\n# --- publishing ---\n\ndate: 2026-01-01\n---\n"
        val done = PropertyValue.Text("done")

        assertEquals(
            listOf(
                "---\nstatus: done\n# --- publishing ---\n\ndate: 2026-01-01\n---\n",
                "---\n# --- publishing ---\n\ndate: 2026-01-01\n---\n"
            ),
            listOf(
                patch.set(header, "status", done),
                patch.remove(header, "status")
            )
        )
    }

    @Test
    fun `a list's comment stays when its items change, and an indented line of a block scalar stays its text`() {
        val list = "---\ntags:\n  - a\n  # mine\ntitle: x\n---\n"
        val scalar = "---\nscript: |\n  echo hi\n  # done\ntitle: x\n---\n"

        assertEquals(
            listOf(
                "---\ntags:\n  - a\n  - b\n  # mine\ntitle: x\n---\n",
                "---\nscript: |\n  echo hi\n  # done\ntitle: y\n---\n"
            ),
            listOf(
                patch.set(
                    list,
                    "tags",
                    PropertyValue.Items(listOf("a", "b"))
                ),
                patch.set(
                    scalar,
                    "title",
                    PropertyValue.Text("y")
                )
            )
        )
    }

    @Test
    fun `a template's tags join a list without dropping the comment under it, and bring their own along`() {
        val note = "---\ntags:\n  - work\n# kept\n\nstatus: draft\n---\n"
        val template = "---\ntags:\n  - meeting\ntype: sync\n# from the template\n---\n"

        assertEquals(
            "---\ntags:\n  - work\n  - meeting\n# kept\n\nstatus: draft\ntype: sync\n" +
                "# from the template\n---\n",
            merge.merge(note, template)
        )
    }

    @Test
    fun `the comment and blank lines among a list's items stay where they were when it changes`() {
        val header = "---\ntags:\n  # people\n  - ana\n\n  # places\n  - lima\n  - rome\n---\n"

        fun with(vararg items: String) = patch.set(header, "tags", PropertyValue.Items(items.toList()))

        assertEquals(
            listOf(
                "---\ntags:\n  # people\n  - ana\n\n  # places\n  - lima\n  - rome\n  - oslo\n---\n",
                "---\ntags:\n  # people\n  - ana\n\n  # places\n  - oslo\n  - rome\n---\n",
                "---\ntags:\n  # people\n\n  # places\n  - lima\n  - rome\n---\n",
                "---\ntags:\n  # people\n\n  # places\n---\n",
                "---\ntags:\n  # people\n  - ana\n\n  # places\n  - lima\n  - rome\n  - oslo\n---\n"
            ),
            listOf(
                with("ana", "lima", "rome", "oslo"),
                with("ana", "oslo", "rome"),
                with("lima", "rome"),
                with(),
                merge.merge(header, "---\ntags:\n  - oslo\n---\n")
            )
        )
    }

    @Test
    fun `an item with nothing in it goes when the list gets a value`() {
        val headers = listOf("  - ", "  - \"\"", "  -").map { "---\ntags:\n$it\n---\n" }
        val value = PropertyValue.Items(listOf("work"))
        val expected = "---\ntags:\n  - work\n---\n"

        assertEquals(headers.map { expected }, headers.map { patch.set(it, "tags", value) })
    }

    @Test
    fun `a comment line inside a list over several lines goes under it when it is written on one`() {
        val header = "---\ntags: [\n  work,\n  # later\n  idea\n]\n---\n"

        assertEquals(
            "---\ntags: [work, idea, corn]\n  # later\n---\n",
            patch.set(header, "tags", PropertyValue.Items(listOf("work", "idea", "corn")))
        )
    }

    @Test
    fun `a property cleared with a comment on its line has no value, and takes another one before it`() {
        val header = "---\nstatus: draft # for now\n---\n"
        val cleared = patch.set(header, "status", PropertyValue.Text(""))

        assertEquals(
            listOf(
                "---\nstatus: # for now\n---\n",
                PropertyValue.Text(""),
                "---\nstatus: done # for now\n---\n"
            ),
            listOf(cleared, valueOf(cleared), patch.set(cleared, "status", PropertyValue.Text("done")))
        )
    }

    @Test
    fun `a comment on a list's own line, or in place of an item, is no part of it and stays there`() {
        val header = "---\ntags: # mine\n  - work\n---\n"
        val items = PropertyValue.Items(listOf("work", "idea"))
        val template = "---\ntags:\n  - idea\n---\n"

        assertEquals(
            listOf(
                PropertyValue.Items(listOf("work")),
                "---\ntags: # mine\n  - work\n  - idea\n---\n",
                "---\ntags: # mine\n  - work\n  - idea\n---\n",
                PropertyValue.Items(listOf("work"))
            ),
            listOf(
                valueOf(header),
                patch.set(header, "tags", items),
                merge.merge("---\ntags: [work] # mine\n---\n", template),
                valueOf("---\ntags:\n  - # later\n  - work\n---\n")
            )
        )
    }

    private fun valueOf(header: String): PropertyValue =
        (FrontmatterReader().read(header) as FrontmatterContent.Properties).properties.single().value

    @Test
    fun `a comment beside an item is no part of it, and stays on its line when the list changes`() {
        val header = "---\ntags:\n  - recipe # favourite\n  - \"to try\" # soon\n---\n"
        val reader = FrontmatterReader()
        val items = PropertyValue.Items(listOf("recipe", "to try"))

        val read = (reader.read(header) as FrontmatterContent.Properties).properties.single().value

        assertEquals(
            listOf(
                items,
                listOf("recipe", "to try"),
                "---\ntags:\n  - recipe # favourite\n  - \"to try\" # soon\n  - corn\n---\n",
                "---\ntags:\n  - recipe # favourite\n  - \"to try\" # soon\n  - corn\n---\n"
            ),
            listOf(
                read,
                reader.metadataOf(header).tags,
                patch.set(header, "tags", PropertyValue.Items(items.items + "corn")),
                merge.merge(header, "---\ntags:\n  - corn\n---\n")
            )
        )
    }
}
