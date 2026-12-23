package app.notekea.clips.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** A clipped note read back: its list of pages and its original text, found by their headings as headings read. */
class WebSourceNoteTest {
    @Test
    fun `a clip's mark is one property under its source, whatever its line ends`() {
        val note = "---\nsource: \"https://x.com/a\"\nclipped: 2026-10-01\n---\n\n## Original text\n\nOne.\n\nTwo.\n"
        val marked = WebSourceNote.marked(note)
        val windows = WebSourceNote.marked(note.replace("\n", "\r\n"))

        assertEquals(
            listOf<Any>(1, marked, marked, ArticleChange.NEW),
            listOf(
                marked.lines().count { it.startsWith("article-hash: ") },
                WebSourceNote.marked(marked),
                windows.replace("\r\n", "\n"),
                WebSourceNote.changeOf(windows, "Three.")
            )
        )
    }

    // The seventh review of 2026-12-20: the headings were found only as written, `## Pages` and nothing else.
    @Test
    fun `the pages and the original text are found under headings with more spaces or closing marks`() {
        val note = "## Pages ##\n- [[Docs/Rows|Rows]]\n\n##  Original text\n\nThe article.\n"

        assertEquals(
            listOf<Any>(true, "The article.", listOf("Rows")),
            listOf(
                WebSourceNote.hasPages(note),
                WebSourceNote.originalOf(note),
                WebSourceNote.pagesOf(note)
            )
        )
    }
}
