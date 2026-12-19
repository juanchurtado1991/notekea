package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the editor always draws as a card: a file on a line of its own, closed code, a query and a divider. */
class NoteCardTest {
    @Test
    fun `a file on its own line, closed code, a query and a divider are cards, and nothing else is`() {
        val cards = mapOf(
            "![[photo.png]]\n" to CardKind.FILE,
            "![A video](https://youtu.be/abcdefghijk)" to CardKind.FILE,
            "![[Other note]]" to CardKind.FILE,
            "```kotlin\nval a = 1\n```\n\n" to CardKind.CODE,
            "~~~\n```\n~~~" to CardKind.CODE,
            "```query\ncolumns: [tags]\n```" to CardKind.QUERY,
            "---\n\n" to CardKind.DIVIDER,
            "* * *" to CardKind.DIVIDER,
            "___" to CardKind.DIVIDER,
            "--" to null,
            "***bold***" to null,
            "See ![[photo.png]]" to null,
            "```\nnot closed" to null,
            "```\none\n```\ntext" to null,
            "Text" to null,
            "" to null
        )

        assertEquals(
            expected = cards.values.toList(),
            actual = cards.keys.map { NoteCard.of(text = it, start = 0)?.kind }
        )
    }

    @Test
    fun `a card knows its place in the note, without the blank lines after it`() {
        val card = NoteCard.of(text = "![[photo.png]]\n\n", start = 10)

        assertEquals(
            expected = 10 until 24,
            actual = card?.range
        )

        assertEquals(
            expected = 10 until 24,
            actual = card?.embed?.range
        )
    }

    @Test
    fun `a card leaves a note with its line`() {
        val texts = listOf("One\n![[a.png]]\nTwo", "One\n![[a.png]]", "![[a.png]]")

        assertEquals(
            expected = listOf("One\nTwo", "One", ""),
            actual = texts.map { text ->
                val start = text.indexOf(string = "![[")
                val card = start until start + "![[a.png]]".length
                text.removeRange(range = CardLines.lineOf(text = text, range = card))
            }
        )
    }
}
