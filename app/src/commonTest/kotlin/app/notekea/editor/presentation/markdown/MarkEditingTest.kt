package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals

/** What typing and deleting do beside the marks the field hides; `|` is the cursor, `[` and `]` the selection. */
class MarkEditingTest {
    @Test
    fun `a deletion inside a format keeps its marks, and the last of its text takes both`() {
        assertEquals(
            expected = listOf(
                "a **bol|** b",
                "a **|ld** b",
                "a | b",
                "a | b",
                "a | b",
                "|"
            ),
            actual = listOf(
                delete(marked = "a **bol<d**> b"),
                delete(marked = "a [**bo]ld** b"),
                delete(marked = "a **<b>** b"),
                delete(marked = "a [~~old~~] b"),
                delete(marked = "a ==[lit]== b"),
                delete(marked = "[**all** of _it_]")
            )
        )
    }

    @Test
    fun `a key that finds only marks beside it deletes nothing`() {
        assertEquals(
            expected = listOf("a |**bold** b", "# |Title"),
            actual = listOf(
                delete(marked = "a <**>bold** b"),
                delete(marked = "<# >Title")
            )
        )
    }

    @Test
    fun `text typed over part of a format stays in it, over all of it too, and over more than it not`() {
        assertEquals(
            expected = listOf("a **new|ld** b", "a **new|** b", "a new| b"),
            actual = listOf(
                delete(marked = "a [**bo]ld** b", typed = "new"),
                delete(marked = "a **[bold]** b", typed = "new"),
                delete(marked = "[a **bold**] b", typed = "a new")
            )
        )
    }

    @Test
    fun `a line that joins the one above loses its marks, a line selected whole goes with them`() {
        assertEquals(
            expected = listOf("one|two", "- one|two", "# |Two", "one\n|three", "|"),
            actual = listOf(
                delete(marked = "one<\n>- two"),
                delete(marked = "- one[\n> - ]two"),
                delete(marked = "[one\n]# Two"),
                delete(marked = "one\n[- two\n]three"),
                delete(marked = "[# Title\n- [ ] one]")
            )
        )
    }

    @Test
    fun `two halves of a format that come together are one`() {
        assertEquals(
            expected = listOf("**on|e**", "- **on|e**"),
            actual = listOf(
                delete(marked = "**on**<\n>**e**"),
                delete(marked = "- **on**<\n>- **e**")
            )
        )
    }

    @Test
    fun `the deck's tag stays while text beside it is deleted, and goes with all the text`() {
        assertEquals(
            expected = listOf("one|\n\n#flashcards", "#flashcards\n\non|", "|"),
            actual = listOf(
                delete(marked = "one<\n>\n\n#flashcards"),
                delete(marked = "#flashcards\n\non<e>"),
                delete(marked = "[#flashcards\n\none]")
            )
        )
    }

    @Test
    fun `the cursor stands after a line's marks, inside a format's end and after a link`() {
        assertEquals(
            expected = listOf("# |Title", "- [ ] |one", "a **bold|** b", "a |**bold** b", "a [[Note]]| b"),
            actual = listOf(
                settle(marked = "<# >Title"),
                settle(marked = "-< >[ ] one"),
                settle(marked = "a **bold<**> b"),
                settle(marked = "a <**>bold** b"),
                settle(marked = "a [[Note<]]> b")
            )
        )
    }

    @Test
    fun `text typed before a line's marks goes after them, and enter there leaves a line above a heading`() {
        assertEquals(
            expected = listOf("# x|Title", "- x|one", "\n# |Title", "#flashcards x|", "plainx|"),
            actual = listOf(
                type(marked = "|# Title", text = "x"),
                type(marked = "|- one", text = "x"),
                type(marked = "# |Title", text = "\n"),
                type(marked = "|#flashcards", text = "x"),
                type(marked = "plain|", text = "x")
            )
        )
    }

    private fun editing(text: String) = MarkEditing(
        shown = ShownTextBuilder().of(
            note = text,
            window = TextRange(start = 0, end = text.length),
            marks = ShownMarks.HIDDEN
        )
    )

    /** The text after deleting what is between `[` and `]`, a selection, or `<` and `>`, what a key named. */
    private fun delete(marked: String, typed: String = ""): String {
        val isSelection = '<' !in marked
        val (text, start, end) = unmark(marked = marked, isSelection = isSelection)

        val edit = editing(text = text).replacement(
            start = start,
            end = end,
            text = typed,
            isSelection = isSelection
        )

        return applied(text = text, edit = edit)
    }

    private fun settle(marked: String): String {
        val (text, start, end) = unmark(marked = marked, isSelection = false)
        val place = editing(text = text).settled(selection = TextRange(start = start, end = end))
        return text.replaceRange(startIndex = place.min, endIndex = place.max, replacement = "|")
    }

    private fun type(marked: String, text: String): String {
        val offset = marked.indexOf(char = '|')

        val note = marked.removeRange(
            startIndex = offset,
            endIndex = offset + 1
        )

        val edit = editing(text = note).insertion(offset = offset, text = text)
            ?: MarkEdit(insertAt = offset, inserted = text)

        return applied(text = note, edit = edit)
    }

    private fun applied(text: String, edit: MarkEdit): String = buildString {
        text
            .indices
            .plus(element = text.length)
            .forEach { index ->
                if (index == edit.insertAt) append(edit.inserted)
                if (index == edit.cursorAfter) append('|')

                val isDeleted = edit.deleted.any {
                    index in it
                }

                if (index < text.length && !isDeleted) append(text[index])
            }
    }

    private fun unmark(marked: String, isSelection: Boolean): Triple<String, Int, Int> {
        val open = if (isSelection) '[' else '<'
        val close = if (isSelection) ']' else '>'
        val start = marked.indexOf(char = open)
        val end = marked.lastIndexOf(char = close)

        val text = marked.removeRange(
            startIndex = end,
            endIndex = end + 1
        )
            .removeRange(
                startIndex = start,
                endIndex = start + 1
            )

        return Triple(
            first = text,
            second = start,
            third = end - 1
        )
    }
}
