package app.notekea.editor.domain

import app.notekea.core.domain.markdown.ListLine
import kotlin.test.Test
import kotlin.test.assertEquals

class ListLineTest {
    private val editing = ListEditing()

    @Test
    fun `a line holding a character Regex takes for a line end is still read, whole`() {
        assertEquals(
            LINE_ENDS.map {
                "- " to "a${it}b"
            },
            LINE_ENDS.map { char ->
                ListLine.of(line = "- a${char}b").let {
                    it.marker to it.content
                }
            }
        )
    }

    @Test
    fun `a line ending in such a character keeps it`() {
        assertEquals(
            LINE_ENDS.map { "a$it" },
            LINE_ENDS.map { ListLine.of("- a$it").content }
        )
    }

    @Test
    fun `every list key works on a line holding such a character`() {
        LINE_ENDS.forEach { char ->
            val text = "- a\n- b${char}c"
            val end = text.length

            assertEquals(
                "- a\n- b${char}c\n- ",
                applied(text, end, ListAction.NEW_ITEM)
            )

            assertEquals(
                "- a\n  - b${char}c",
                applied(text, end, ListAction.INDENT)
            )

            assertEquals(
                "- a\nb${char}c",
                applied(
                    text,
                    text.indexOf('b'),
                    ListAction.REMOVE_MARKER
                )
            )
        }
    }

    private fun applied(text: String, cursor: Int, action: ListAction): String {
        val edit = requireNotNull(
            editing.edit(
                text,
                cursor,
                cursor,
                action
            )
        )

        return text.replaceRange(
            edit.start,
            edit.end,
            edit.replacement
        )
    }

    private companion object {
        val LINE_ENDS = listOf(' ', ' ', '\u0085', '\r')
    }
}
