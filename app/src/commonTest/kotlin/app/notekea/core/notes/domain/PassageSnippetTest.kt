package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.index.PassageSnippet
import kotlin.test.Test
import kotlin.test.assertEquals

/** A related note's quote: its passage without headings, the sentence that shares most words lit. */
class PassageSnippetTest {
    @Test
    fun `the sentence sharing most words with the open note is the highlight, headings left out`() {
        val snippet = PassageSnippet.of(
            "## Soup\nRipe tomatoes roasted with garlic. Summer tomatoes from the beds make it sweeter.",
            setOf("tomatoes", "beds", "summer")
        )

        assertEquals(
            "Summer tomatoes from the beds make it sweeter.",
            snippet.text.substring(snippet.highlight).trim()
        )

        assertEquals(
            false,
            "## Soup" in snippet.text
        )
    }

    @Test
    fun `with no word in common the first sentence is the highlight`() {
        val snippet = PassageSnippet.of(
            "Quartz counters. Six weeks.",
            setOf("garden")
        )

        assertEquals(
            "Quartz counters.",
            snippet.text.substring(snippet.highlight).trim()
        )
    }

    // Design review: Related quoted the raw Markdown of a callout and of a task ("> [!summary]", "- [ ]", "[[").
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

    // A passage shares many words with its note: marking them all would mark whole lines in Related.
    @Test
    fun `the keywords are the few longest shared words, wherever they repeat`() {
        val snippet = PassageSnippet.of(
            "Serializer writes the bytes of the serializer into small pooled buffers fast.",
            setOf("serializer", "writes", "bytes", "small", "pooled", "buffers", "fast")
        )

        assertEquals(
            "serializer",
            snippet.text.substring(snippet.keywords.first()).lowercase()
        )

        assertEquals(4, snippet.keywords.size)
    }

    // Bug hunt S3: a dot inside a number or a version ended the sentence, so a snippet started at "500 euros".
    @Test
    fun `a sentence ends at its mark before a space or the end, not at a dot inside a number`() {
        val snippet = PassageSnippet.of(
            "Intro here. It costs 3.500 euros for v2.1 now. Then more.",
            setOf("euros")
        )

        assertEquals(
            "It costs 3.500 euros for v2.1 now.",
            snippet.text.substring(snippet.highlight).trim()
        )
    }

    // Bug hunt S8: a comment line in a code block was left out as a heading.
    @Test
    fun `a hash line inside a code block is no heading and stays in the text`() {
        val snippet = PassageSnippet.of(
            "## Setup\n```bash\n# install first\n```\nThen run it.",
            setOf("install")
        )

        assertEquals("```bash # install first ``` Then run it.", snippet.text)
    }
}
