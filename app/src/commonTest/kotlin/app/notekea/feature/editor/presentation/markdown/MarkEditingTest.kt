package app.notekea.feature.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals

/** `|` is the cursor, `[` and `]` the selection. */
class MarkEditingTest {
    @Test
    fun `a deletion inside a format keeps its marks, and the last of its text takes both`() {
        assertEquals(
            listOf(
                "a **bol|** b",
                "a **|ld** b",
                "a | b",
                "a | b",
                "a | b",
                "|"
            ),
            listOf(
                delete("a **bol<d**> b"),
                delete("a [**bo]ld** b"),
                delete("a **<b>** b"),
                delete("a [~~old~~] b"),
                delete("a ==[lit]== b"),
                delete("[**all** of _it_]")
            )
        )
    }

    @Test
    fun `a key that finds only marks beside it deletes nothing`() {
        assertEquals(listOf("a |**bold** b", "# |Title"), listOf(delete("a <**>bold** b"), delete("<# >Title")))
    }

    @Test
    fun `text typed over part of a format stays in it, over all of it too, and over more than it not`() {
        assertEquals(
            listOf("a **new|ld** b", "a **new|** b", "a new| b"),
            listOf(
                delete("a [**bo]ld** b", "new"),
                delete("a **[bold]** b", "new"),
                delete("[a **bold**] b", "a new")
            )
        )
    }

    @Test
    fun `text typed over a selection that begins with hidden marks goes where the selection was`() {
        assertEquals(
            listOf("See new| here", "See new| here", "See new| here", "See n|", "new|"),
            listOf(
                delete("See [**bold** words] here", "new"),
                delete("See [[[Note]]] here", "new"),
                delete("See [[docs](https://a.b)] here", "new"),
                delete("See [[[Note]]]", "n"),
                delete("[# Title **bold**]", "new")
            )
        )
    }

    @Test
    fun `a line that joins the one above loses its marks, a line selected whole goes with them`() {
        assertEquals(
            listOf("one|two", "- one|two", "# |Two", "one\n|three", "|"),
            listOf(
                delete("one<\n>- two"),
                delete("- one[\n> - ]two"),
                delete("[one\n]# Two"),
                delete("one\n[- two\n]three"),
                delete("[# Title\n- [ ] one]")
            )
        )
    }

    @Test
    fun `two halves of a format that come together are one`() {
        assertEquals(listOf("**on|e**", "- **on|e**"), listOf(delete("**on**<\n>**e**"), delete("- **on**<\n>- **e**")))
    }

    @Test
    fun `a format deleted whole beside another of its kind leaves the other as it was`() {
        assertEquals("|**two**", delete("[**one** ]**two**"))
    }

    @Test
    fun `the deck's tag stays while text beside it is deleted, and goes with all the text`() {
        assertEquals(
            listOf("one|\n\n#flashcards", "#flashcards\n\non|", "|"),
            listOf(
                delete("one<\n>\n\n#flashcards"),
                delete("#flashcards\n\non<e>"),
                delete("[#flashcards\n\none]")
            )
        )
    }

    @Test
    fun `the cursor stands after a line's marks, inside a format's end and after a link`() {
        assertEquals(
            listOf("# |Title", "- [ ] |one", "a **bold|** b", "a |**bold** b", "a [[Note]]| b"),
            listOf(
                settle("<# >Title"),
                settle("-< >[ ] one"),
                settle("a **bold<**> b"),
                settle("a <**>bold** b"),
                settle("a [[Note<]]> b")
            )
        )
    }

    @Test
    fun `text typed before a line's marks goes after them, and enter there leaves a line above a heading`() {
        assertEquals(
            listOf("# x|Title", "- x|one", "\n# |Title", "#flashcards x|", "plainx|"),
            listOf(
                type("|# Title", "x"),
                type("|- one", "x"),
                type("# |Title", "\n"),
                type("|#flashcards", "x"),
                type("plain|", "x")
            )
        )
    }

    private fun editing(text: String) = MarkEditing(
        ShownTextBuilder().of(
            text,
            TextRange(0, text.length),
            ShownMarks.HIDDEN
        )
    )

    /** Deletes the selection between `[` and `]`, or what a key named between `<` and `>`. */
    private fun delete(marked: String, typed: String = ""): String {
        val isSelection = '<' !in marked
        val (text, start, end) = unmark(marked, isSelection)

        val edit = editing(text = text).replacement(
            start,
            end,
            typed,
            isSelection
        )

        return applied(text, edit)
    }

    private fun settle(marked: String): String {
        val (text, start, end) = unmark(marked, false)
        val place = editing(text = text).settled(TextRange(start, end))
        return text.replaceRange(place.min, place.max, "|")
    }

    private fun type(marked: String, text: String): String {
        val offset = marked.indexOf('|')

        val note = marked.removeRange(offset, offset + 1)

        val edit = editing(text = note).insertion(offset, text)
            ?: MarkEdit(offset, inserted = text)

        return applied(note, edit)
    }

    private fun applied(text: String, edit: MarkEdit): String {
        val change = edit.on(text)
        return change.on(text).replaceRange(change.selectionStart, change.selectionEnd, "|")
    }

    private fun unmark(marked: String, isSelection: Boolean): Triple<String, Int, Int> {
        val open = if (isSelection) '[' else '<'
        val close = if (isSelection) ']' else '>'
        val start = marked.indexOf(open)
        val end = marked.lastIndexOf(close)

        val text = marked
            .removeRange(startIndex = end, endIndex = end + 1)
            .removeRange(start, start + 1)

        return Triple(
            text,
            start,
            end - 1
        )
    }
}
