package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ListEditingTest {
    private val editing = ListEditing()

    @Test
    fun `enter continues bullets, numbers, tasks and quotes, carrying the text after the cursor`() {
        assertEquals(
            listOf(
                "- Flour\n- |",
                "1. Flour\n2. |",
                "- [x] Flour\n- [ ] |",
                "  * Flour\n  * |",
                "> [!tip] Tip\n> |",
                "> - Flour\n> - |",
                "- Corn\n- |flour"
            ),
            listOf(
                "- Flour|",
                "1. Flour|",
                "- [x] Flour|",
                "  * Flour|",
                "> [!tip] Tip|",
                "> - Flour|",
                "- Corn|flour"
            ).map { apply(it, ListAction.NEW_ITEM) }
        )
    }

    @Test
    fun `enter on an empty item ends the list, and keeps its usual meaning elsewhere`() {
        assertEquals(
            listOf<String?>("- Flour\n|", "1. Flour\n|", null, null, null),
            listOf(
                "- Flour\n- |",
                "1. Flour\n2. |",
                "Plain text|",
                "|- Flour",
                "```\n- inside code|\n```"
            ).map { applyOrNull(it, ListAction.NEW_ITEM) }
        )
    }

    @Test
    fun `tab nests an item under the text of the item above, shift tab takes it back to its parent's level`() {
        assertEquals(
            listOf(
                "- Cook\n  - Arepas|",
                "1. Cook\n   1. Arepas|",
                "- [ ] Cook\n  - [ ] Arepas|",
                "- Cook\n- Arepas|",
                "- Cook\n  - Arepas\n  - Soak|"
            ),
            listOf(
                apply("- Cook\n- Arepas|", ListAction.INDENT),
                apply("1. Cook\n1. Arepas|", ListAction.INDENT),
                apply("- [ ] Cook\n- [ ] Arepas|", ListAction.INDENT),
                apply("- Cook\n  - Arepas|", ListAction.OUTDENT),
                apply("- Cook\n  - Arepas\n    - Soak|", ListAction.OUTDENT)
            )
        )
    }

    @Test
    fun `tab on several selected items moves them together, and on the first item or plain text changes nothing`() {
        assertEquals(
            listOf<String?>("- Cook\n  - [Arepas\n  - Pasta]", "- First|", null),
            listOf(
                applyOrNull("- Cook\n- [Arepas\n- Pasta]", ListAction.INDENT),
                applyOrNull("- First|", ListAction.INDENT),
                applyOrNull("Plain|", ListAction.INDENT)
            )
        )
    }

    @Test
    fun `backspace right after a marker removes it, elsewhere it deletes as usual`() {
        assertEquals(
            listOf<String?>("|Flour", "  |", "> |", null, null),
            listOf(
                applyOrNull("- [ ] |Flour", ListAction.REMOVE_MARKER),
                applyOrNull("  1. |", ListAction.REMOVE_MARKER),
                applyOrNull("> - |", ListAction.REMOVE_MARKER),
                applyOrNull("- Fl|our", ListAction.REMOVE_MARKER),
                applyOrNull("> |quote", ListAction.REMOVE_MARKER)
            )
        )
    }

    @Test
    fun `list keys type as usual inside a long fence with a shorter one in it`() {
        assertEquals(
            listOf(null, "````\n```\n````\n- a\n- |"),
            listOf(
                applyOrNull("````\n```\n- a|\n````", ListAction.NEW_ITEM),
                applyOrNull("````\n```\n````\n- a|", ListAction.NEW_ITEM)
            )
        )
    }

    @Test
    fun `tab nests an item of a quote or callout after its quote marks, and shift+tab takes it back`() {
        assertEquals(
            listOf(
                "> - a\n>   - b|",
                "> [!tip] Tip\n> - a\n>   - b|",
                "> > 1. a\n> >    1. b|",
                ">- a\n>  - b|",
                "  > - a\n  >   - b|",
                "> - a\n> - b|",
                "> - a\n>   - b\n>   - c|"
            ),
            listOf(
                apply("> - a\n> - b|", ListAction.INDENT),
                apply("> [!tip] Tip\n> - a\n> - b|", ListAction.INDENT),
                apply("> > 1. a\n> > 1. b|", ListAction.INDENT),
                apply(">- a\n>- b|", ListAction.INDENT),
                apply("  > - a\n  > - b|", ListAction.INDENT),
                apply("> - a\n>   - b|", ListAction.OUTDENT),
                apply("> - a\n>   - b\n>     - c|", ListAction.OUTDENT)
            )
        )
    }

    @Test
    fun `an item nested in a quote is a list item, for enter and backspace too`() {
        assertEquals(
            listOf("> - a\n>   - b\n>   - |", "> - a\n>   |"),
            listOf(
                apply("> - a\n>   - b|", ListAction.NEW_ITEM),
                apply("> - a\n>   - |", ListAction.REMOVE_MARKER)
            )
        )
    }

    private fun apply(
        marked: String,
        action: ListAction
    ): String = applyOrNull(marked, action) ?: error("No edit for $marked")

    /**
     * The text after [action] on [marked], where `|` is the cursor or `[` … `]` the selection, written back the same
     * way; null when the key keeps its usual meaning.
     */
    private fun applyOrNull(marked: String, action: ListAction): String? {
        val (text, start, end) = unmark(marked)

        val edit = editing.edit(
            text,
            start,
            end,
            action
        ) ?: return null

        val result = text.replaceRange(
            edit.start,
            edit.end,
            edit.replacement
        )

        return if (edit.selectionStart == edit.selectionEnd) {
            result.substring(startIndex = 0, endIndex = edit.selectionStart) + "|" +
                result.substring(edit.selectionStart)
        } else {
            result.substring(startIndex = 0, endIndex = edit.selectionStart) + "[" +
                result.substring(
                    edit.selectionStart,
                    edit.selectionEnd
                ) + "]" +
                result.substring(edit.selectionEnd)
        }
    }

    private fun unmark(marked: String): Triple<String, Int, Int> {
        val cursor = marked.indexOf('|')
        if (cursor >= 0) return Triple(marked.removeRange(cursor..cursor), cursor, cursor)

        val start = marked.indexOf(
            '[',
            marked.indexOf(char = '\n').coerceAtLeast(0)
        )

        val end = marked.lastIndexOf(']')
        val text = marked.removeRange(range = end..end).removeRange(start..start)

        return Triple(text, start, end - 1)
    }
}
