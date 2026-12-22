package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteDocumentTest {
    @Test
    fun `frontmatter goes to the header and the body is what follows it`() {
        val document = NoteDocument.fromText("---\ntags: [recipe]\n---\n# Arepas\n")

        assertEquals(
            NoteDocument(
                "---\ntags: [recipe]\n---\n",
                "# Arepas\n",
                false
            ),
            document
        )
    }

    @Test
    fun `a byte order mark stays in the header, with or without frontmatter`() {
        assertEquals(
            listOf("\uFEFF" to "# Note", "\uFEFF---\na: 1\n---\n" to "Body"),
            listOf("\uFEFF# Note", "\uFEFF---\na: 1\n---\nBody").map {
                NoteDocument.fromText(text = it).let { document ->
                    document.header to document.body
                }
            }
        )
    }

    @Test
    fun `windows line breaks are edited as plain breaks and written back`() {
        val text = "---\r\ntags: [a]\r\n---\r\nLine one\r\nLine two\r\n"

        val document = NoteDocument.fromText(text)

        assertEquals(
            Triple("---\r\ntags: [a]\r\n---\r\n", "Line one\nLine two\n", true),
            Triple(document.header, document.body, document.usesCrLf)
        )

        assertEquals(
            "---\r\ntags: [a]\r\n---\r\nLine one\r\nChanged\r\n",
            document.copy(body = "Line one\nChanged\n").toText()
        )
    }

    @Test
    fun `text that only looks like frontmatter is all body`() {
        val texts = listOf(
            "---\ntitle: never closed\n# Note",
            "----\na: 1\n----\nBody",
            "Intro\n---\na: 1\n---\n",
            " ---\na: 1\n---\nBody",
            ""
        )

        assertEquals(
            texts,
            texts.map { NoteDocument.fromText(it).body }
        )
    }

    // Bug hunt K2: a fence with trailing spaces was frontmatter for the metadata reader and body here.
    @Test
    fun `fences with trailing spaces hold frontmatter, and a dots line does not close it`() {
        assertEquals(
            listOf(
                "---  \na: 1\n--- \t\n" to "Body",
                "" to "---\na: 1\n...\nBody"
            ),
            listOf("---  \na: 1\n--- \t\nBody", "---\na: 1\n...\nBody").map {
                NoteDocument.fromText(text = it).let { document ->
                    document.header to document.body
                }
            }
        )
    }

    @Test
    fun `frontmatter without a body or a final line break is all header`() {
        assertEquals(
            NoteDocument("---\na: 1\n---", "", false),
            NoteDocument.fromText("---\na: 1\n---")
        )
    }

    @Test
    fun `a body typed after a closing line that ended the file starts on a line of its own`() {
        val headers = listOf(
            "---\na: 1\n---" to "---\na: 1\n---\nhello",
            "---\r\na: 1\r\n---" to "---\r\na: 1\r\n---\r\nhello",
            "---\na: 1\n---\r" to "---\na: 1\n---\r\nhello",
            "\uFEFF---\na: 1\n---" to "\uFEFF---\na: 1\n---\nhello"
        )

        headers.forEach { (text, expected) ->
            val saved = NoteDocument
                .fromText(text = text)
                .copy(body = "hello")
                .toText()

            assertEquals(expected, saved)

            assertEquals(
                "hello",
                NoteDocument.fromText(saved).body
            )
        }
    }

    @Test
    fun `a body after a byte order mark alone gets no line break before it`() {
        val document = NoteDocument.fromText(text = "\uFEFF").copy(body = "hello")

        assertEquals(
            "\uFEFFhello",
            document.toText()
        )
    }

    @Test
    fun `every note is written back exactly as it was read`() {
        val texts = listOf(
            "---\ntags: [recipe]\n---\n# Arepas\n",
            "\uFEFF---\r\na: 1\r\n---\r\nBody\r\n",
            "Mixed\r\nline\nbreaks\r\n",
            "Lone\rcarriage return",
            "---\na: 1\n---",
            "No frontmatter at all",
            ""
        )

        assertEquals(
            texts,
            texts.map { NoteDocument.fromText(it).toText() }
        )
    }

    // The code review of 2026-12-11: a CRLF note whose body had no line break got LF lines typed after it.
    @Test
    fun `a body without a line break of its own takes the header's windows line breaks`() {
        val document = NoteDocument.fromText("---\r\ntitle: x\r\n---\r\nHello")

        assertEquals(
            "---\r\ntitle: x\r\n---\r\nHello\r\nmore\r\n",
            document.copy(body = "Hello\nmore\n").toText()
        )
    }

    @Test
    fun `text added is the body's last paragraph, in the note's own line endings`() {
        val written = listOf("---\na: 1\n---\n", "Plan\n\n\n", "One\r\nTwo\r\n").map {
            NoteDocument.fromText(it).withAppended("[[Home]]").toText()
        }

        assertEquals(
            listOf("---\na: 1\n---\n[[Home]]\n", "Plan\n\n[[Home]]\n", "One\r\nTwo\r\n\r\n[[Home]]\r\n"),
            written
        )
    }
}
