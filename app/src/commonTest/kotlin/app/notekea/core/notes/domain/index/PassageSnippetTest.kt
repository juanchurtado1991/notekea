package app.notekea.core.notes.domain.index

import app.notekea.core.notes.domain.text.MarkdownLineStripper
import kotlin.test.Test
import kotlin.test.assertEquals

class PassageSnippetTest {
    @Test
    fun `the sentence sharing most words with the open note is the highlight, headings left out`() {
        val snippet = PassageSnippet.of(
            "## Soup\nRipe tomatoes roasted with garlic. Summer tomatoes from the beds make it sweeter.",
            setOf("tomatoes", "beds", "summer")
        )

        assertEquals("Summer tomatoes from the beds make it sweeter.", snippet.text.substring(snippet.highlight).trim())

        assertEquals(false, "## Soup" in snippet.text)
    }

    @Test
    fun `with no word in common the first sentence is the highlight`() {
        val snippet = PassageSnippet.of("Quartz counters. Six weeks.", setOf("garden"))

        assertEquals("Quartz counters.", snippet.text.substring(snippet.highlight).trim())
    }

    @Test
    fun `lines are quoted as given plain, and one left with nothing is skipped`() {
        val stripper = MarkdownLineStripper()

        val snippet = PassageSnippet.of(
            "## Beds\n> [!summary]\n> Tomatoes ripen in [[July]].\n- [ ] Water the **beds**",
            setOf("tomatoes"),
            plain = { stripper.strip(it, emptyList()).text }
        )

        assertEquals("Tomatoes ripen in July. Water the beds", snippet.text)
    }

    @Test
    fun `the keywords are the few longest shared words, wherever they repeat`() {
        val snippet = PassageSnippet.of(
            "Serializer writes the bytes of the serializer into small pooled buffers fast.",
            setOf("serializer", "writes", "bytes", "small", "pooled", "buffers", "fast")
        )

        assertEquals("serializer", snippet.text.substring(snippet.keywords.first()).lowercase())

        assertEquals(4, snippet.keywords.size)
    }

    @Test
    fun `a sentence ends at its mark before a space or the end, not at a dot inside a number`() {
        val snippet = PassageSnippet.of("Intro here. It costs 3.500 euros for v2.1 now. Then more.", setOf("euros"))

        assertEquals("It costs 3.500 euros for v2.1 now.", snippet.text.substring(snippet.highlight).trim())
    }

    @Test
    fun `a hash line inside a code block is no heading and stays in the text`() {
        val snippet = PassageSnippet.of("## Setup\n```bash\n# install first\n```\nThen run it.", setOf("install"))

        assertEquals("```bash # install first ``` Then run it.", snippet.text)
    }
}
