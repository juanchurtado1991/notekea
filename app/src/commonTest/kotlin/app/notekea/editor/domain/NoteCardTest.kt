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
            cards.values.toList(),
            cards.keys.map { NoteCard.of(it, 0)?.kind }
        )
    }

    @Test
    fun `a card knows its place in the note, without the blank lines after it`() {
        val card = NoteCard.of("![[photo.png]]\n\n", 10)

        assertEquals(
            10 until 24,
            card?.range
        )

        assertEquals(
            10 until 24,
            card?.embed?.range
        )
    }

    @Test
    fun `a card leaves a note with its line`() {
        val texts = listOf("One\n![[a.png]]\nTwo", "One\n![[a.png]]", "![[a.png]]")

        assertEquals(
            listOf("One\nTwo", "One", ""),
            texts.map { text ->
                val start = text.indexOf("![[")
                val card = start until start + "![[a.png]]".length
                text.removeRange(CardLines.lineOf(text, card))
            }
        )
    }
}
