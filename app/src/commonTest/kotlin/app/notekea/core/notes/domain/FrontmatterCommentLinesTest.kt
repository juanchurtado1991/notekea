package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.frontmatter.FrontmatterMerge
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of 2026-12-11: the comment and blank lines under a property were part of its lines, so setting,
 * removing or merging it lost them.
 */
class FrontmatterCommentLinesTest {
    private val patch = FrontmatterPatch()
    private val merge = FrontmatterMerge()

    @Test
    fun `the comment and blank lines under a property stay when it is set or removed`() {
        val header = "---\nstatus: draft\n# --- publishing ---\n\ndate: 2026-01-01\n---\n"
        val done = PropertyValue.Text(text = "done")

        assertEquals(
            expected = listOf(
                "---\nstatus: done\n# --- publishing ---\n\ndate: 2026-01-01\n---\n",
                "---\n# --- publishing ---\n\ndate: 2026-01-01\n---\n"
            ),
            actual = listOf(
                patch.set(header = header, key = "status", value = done),
                patch.remove(header = header, key = "status")
            )
        )
    }

    @Test
    fun `a list's comment stays when its items change, and an indented line of a block scalar stays its text`() {
        val list = "---\ntags:\n  - a\n  # mine\ntitle: x\n---\n"
        val scalar = "---\nscript: |\n  echo hi\n  # done\ntitle: x\n---\n"

        assertEquals(
            expected = listOf(
                "---\ntags:\n  - a\n  - b\n  # mine\ntitle: x\n---\n",
                "---\nscript: |\n  echo hi\n  # done\ntitle: y\n---\n"
            ),
            actual = listOf(
                patch.set(
                    header = list,
                    key = "tags",
                    value = PropertyValue.Items(items = listOf("a", "b"))
                ),
                patch.set(
                    header = scalar,
                    key = "title",
                    value = PropertyValue.Text(text = "y")
                )
            )
        )
    }

    @Test
    fun `a template's tags join a list without dropping the comment under it, and bring their own along`() {
        val note = "---\ntags:\n  - work\n# kept\n\nstatus: draft\n---\n"
        val template = "---\ntags:\n  - meeting\ntype: sync\n# from the template\n---\n"

        assertEquals(
            expected = "---\ntags:\n  - work\n  - meeting\n# kept\n\nstatus: draft\ntype: sync\n" +
                "# from the template\n---\n",
            actual = merge.merge(noteHeader = note, templateHeader = template)
        )
    }
}
