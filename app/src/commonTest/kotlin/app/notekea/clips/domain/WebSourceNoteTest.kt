package app.notekea.clips.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** A clipped note read back: its list of pages and its original text, found by their headings as headings read. */
class WebSourceNoteTest {
    // The seventh review of 2026-12-20: the headings were found only as written, `## Pages` and nothing else.
    @Test
    fun `the pages and the original text are found under headings with more spaces or closing marks`() {
        val note = "## Pages ##\n- [[Docs/Rows|Rows]]\n\n##  Original text\n\nThe article.\n"

        assertEquals(
            expected = listOf<Any>(true, "The article.", listOf("Rows")),
            actual = listOf(
                WebSourceNote.hasPages(text = note),
                WebSourceNote.originalOf(text = note),
                WebSourceNote.pagesOf(text = note)
            )
        )
    }
}
