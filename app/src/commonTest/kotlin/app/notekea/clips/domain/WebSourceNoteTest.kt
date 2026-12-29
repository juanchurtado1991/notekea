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
                WebSourceNote.pagesOf(note).map { it.name }
            )
        )
    }

    // The address was read with a pattern of its own: in single quotes, or with a comment, the note was no clip.
    @Test
    fun `a clip's properties are read however YAML lets them be written`() {
        val written = listOf("'https://x.com/a'", "https://x.com/a # the source", "\"https://x.com/a\"").map { source ->
            "---\nsource: $source\nlevels: '2'\n---\n\n## Original text\n\nOne.\n"
        }

        val expected = listOf<Any?>("https://x.com/a", 2, 1)

        assertEquals(
            List(3) { expected },
            written.map { note ->
                val marks = WebSourceNote.marked(note).lines().count { it.startsWith("article-hash: ") }
                listOf(WebSourceNote.sourceOf(note), WebSourceNote.levelsOf(note), marks)
            }
        )
    }

    // The new day took the property's place with the lines under it, and one that is no YAML went with them.
    @Test
    fun `an update dates a clip and keeps a line of its properties that is written wrong`() {
        val note = "---\nsource: https://x.com/a\nclipped: 2026-10-01\nstatus draft\n---\n\n## Original text\n\nOne.\n"

        assertEquals(
            listOf("source: https://x.com/a", "clipped: 2026-10-02", "status draft"),
            WebSourceNote
                .updated(note, "Two.", "2026-10-02")
                .substringBefore("\n---\n\n")
                .lines()
                .drop(1)
                .filterNot { it.startsWith("article-hash: ") }
        )
    }
}
