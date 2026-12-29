package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TextTagFinderTest {
    @Test
    fun `tags of the text are found once each, outside code, links and headings`() {
        val text =
            """
            # Weekend arepas #recipe
            Fry them #recipe #weekend-plan and #recipe/drinks, not #2026 nor a#b.
            See [[Arepas#Ingredients]], [[#Top]], [the top](#top) and `#not-a-tag`.
            ```
            #inside-code
            ```
            ~~~
            #inside-tildes
            ~~~
            Served with #café.
            """.trimIndent()

        assertEquals(
            listOf("recipe", "weekend-plan", "recipe/drinks", "café"),
            TextTagFinder().tags(text.lineSequence())
        )
    }

    @Test
    fun `a shorter fence inside a longer one does not end the code`() {
        val lines = sequenceOf("````", "```", "#inside", "````", "#outside")

        assertEquals(
            listOf("outside"),
            TextTagFinder().tags(lines)
        )
    }

    // Bug hunt S4: parentheses in a link's target, or an address's anchor, ended the target and made a tag.
    @Test
    fun `an anchor after parentheses in a link, in an address or after a quote is no tag`() {
        val lines = sequenceOf(
            "Read [Dune](https://en.wikipedia.org/wiki/Dune_(novel)#Plot) #book",
            "Or https://a.b/c_(d)#top and <a href=\"x\"#anchor> nor key=#value",
            "A (note)#plain stays text"
        )

        assertEquals(
            listOf("book"),
            TextTagFinder().tags(lines)
        )
    }

    // "#हिन्दी" was the tag "ह": its vowel signs are marks, not letters.
    @Test
    fun `a tag in Hindi or Thai is read whole, with its marks`() {
        val text = "Notes on #हिन्दी and #ที่นี่ today."
        assertEquals(listOf("हिन्दी", "ที่นี่"), TextTagFinder().tags(text.lineSequence()))
    }

    @Test
    fun `a keycap before a word makes no tag of it`() {
        assertEquals(emptyList(), TextTagFinder().tags(sequenceOf("Call #\uFE0F\u20E3home")))
    }
}
