package app.notekea.editor.presentation.reading

import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.EmbedKind
import app.notekea.editor.presentation.attachments.AttachmentView
import app.notekea.editor.presentation.model.EditorIntent
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingSegmentTest {
    @Test
    fun `read mode cuts at files on their own line and before each heading`() {
        val text = "Intro\n# One\nBody\n![[a.png]]\n## Two\nEnd\n"
        val start = text.indexOf("![[")

        val view = AttachmentView(
            Embed(
                start..start + 9,
                "a.png",
                EmbedKind.WIKI,
                true
            ),
            AttachmentKind.IMAGE,
            RelativePath("a.png")
        )

        assertEquals(
            listOf(
                ReadingSegment.Markdown("Intro\n", 0),
                ReadingSegment.Markdown("# One\nBody\n", 6),
                ReadingSegment.Attachment(view),
                ReadingSegment.Markdown("## Two\nEnd\n", 28)
            ),
            ReadingSegment.of(
                text,
                listOf(view),
                OutlineFinder().headings(text)
            )
        )
    }

    @Test
    fun `a query block is cut out with its YAML, between the Markdown around it`() {
        val block = "```query\ncolumns: [rating]\n```"

        assertEquals(
            listOf(
                ReadingSegment.Markdown("Books\n\n", 0),
                ReadingSegment.Query("columns: [rating]\n", block),
                ReadingSegment.Markdown("\nThe end\n", 38)
            ),
            ReadingSegment.of(
                "Books\n\n$block\n\nThe end\n",
                emptyList()
            )
        )
    }

    @Test
    fun `an empty query block and one ending the note are blocks too`() {
        assertEquals(
            listOf(
                ReadingSegment.Query("", "```query\n```")
            ),
            ReadingSegment.of("```query\n```", emptyList())
        )
    }

    @Test
    fun `a query fence indented past what opens a block takes nothing with it`() {
        val text = "     ```query\nmiddle\n```kotlin\nval a = 1\n```\n"

        assertEquals(
            listOf(
                ReadingSegment.Markdown(text, 0)
            ),
            ReadingSegment.of(text, emptyList())
        )
    }

    @Test
    fun `a query shown as code inside another block, or never closed, stays Markdown`() {
        val quoted = "````\n```query\ncolumns: [a]\n```\n````\n"
        val open = "```query\ncolumns: [a]\n"
        val other = "```kotlin\nval query = 1\n```\n"

        assertEquals(
            listOf(quoted, open, other).map {
                listOf(
                    ReadingSegment.Markdown(it, 0)
                )
            },
            listOf(quoted, open, other).map {
                ReadingSegment.of(it, emptyList())
            }
        )
    }

    @Test
    fun `a drawn task's checkbox toggles its own line, not an earlier one with the same text`() {
        val text = "# A\n- [ ] x\n# A\n- [ ] x\n"
        val toggles = mutableListOf<Int>()

        val last = ReadingSegment
            .of(
                text,
                emptyList(),
                OutlineFinder().headings(text)
            ).filterIsInstance<ReadingSegment.Markdown>()
            .last()

        taskClicks(
            segment = last,
            textStart = BLOCK_START,
            onIntent = {
                if (it is EditorIntent.OnTaskToggle) toggles += it.stateIndex
            }
        ).invoke(0, 1)

        assertEquals(
            listOf(BLOCK_START + text.lastIndexOf("[ ]") + 1),
            toggles
        )
    }

    private companion object {
        const val BLOCK_START = 5
    }
}
