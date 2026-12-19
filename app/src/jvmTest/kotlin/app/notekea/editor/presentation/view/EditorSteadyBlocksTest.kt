package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A block is drawn by one component and edited in another: entering it with the cursor must move nothing. */
class EditorSteadyBlocksTest {
    /** Where what is painted is: its rows, and its first and last columns. */
    private data class Painted(
        val rows: IntRange,
        val columns: IntRange
    )

    private val steady = mapOf(
        "title 1" to "# A title",
        "title 2" to "## A title",
        "title 3" to "### A title with **bold** and `code`",
        "formats" to "Some **bold**, *italic*, ~~old~~, ==lit== words and `code`",
        "links" to "See [a site](https://example.com) and [[Dough|the dough]] #tag",
        "addresses" to "- https://example.com\n- <https://example.org>",
        "line breaks" to "One line\nand another",
        "a long paragraph" to LONG,
        "bullets" to "- One\n* Two **bold**\n- Three",
        "nested items" to "- One\n  - Two\n    - Three\n- Four",
        "items apart" to "- One\n\n- Two\n  more",
        "numbers" to "1. One\n2. Two\n   1. Three",
        "tasks" to "- [ ] One\n- [X] Two\n  - [ ] Three",
        "a long item" to "- $LONG\n- Two",
        "a quote" to "> A quote with **bold**\n> and more\n>\n> - an item",
        "a callout" to "> [!tip] A title\n> The text\n> and more",
        "a callout with items" to "> [!tip] A title\n> - [ ] One\n> - Two\n>\n> More",
        "a callout's title" to "> [!note] A title",
        "code" to "```kotlin\nval a = 1\n```"
    )

    /** They change on purpose: a table has its bar, a divider its `---`, a picture its frame. */
    private val edited = mapOf(
        "a table" to "| A | B |\n| --- | --- |\n| 1 | 2 |",
        "a divider" to "---",
        "a picture" to "![[photo.png]]"
    )

    @Test
    fun `a block keeps its size and its margins when the cursor enters it`() {
        val moved = steady.mapNotNull { (name, text) ->
            val (drawn, withCursor) = paintedOf(text = text)

            // The two lines and the block: with less, the block was not painted and nothing was compared.
            assertTrue(
                actual = drawn.size > 2,
                message = "$name: $drawn"
            )

            "$name: $drawn -> $withCursor".takeIf { drawn != withCursor }
        }

        assertEquals(expected = emptyList(), actual = moved)
    }

    @Test
    fun `what is under a table, a divider or a picture does not move when the cursor enters it`() =
        edited.forEach { (name, text) ->
            val (drawn, withCursor) = paintedOf(text = text)

            assertEquals(
                expected = drawn.last(),
                actual = withCursor.last(),
                message = name
            )
        }

    /** The note with [text] between two lines, with the cursor in the first one and then in [text]. */
    private fun paintedOf(text: String): Pair<List<Painted>, List<Painted>> {
        val note = "$LINE\n\n$text\n\n$LINE"

        return painted(note = note, cursor = 0) to
            painted(
                note = note,
                cursor = note.indexOf(string = text) + 1
            )
    }

    private fun painted(note: String, cursor: Int): List<Painted> {
        var found = emptyList<Painted>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    EditorContent(
                        state = EditorState(notePath = RelativePath(value = "Note.md")),
                        buffer = TextFieldState(
                            initialText = note,
                            initialSelection = TextRange(index = cursor)
                        ),
                        platformConventions = PreviewPlatformConventions.linux,
                        onIntent = {}
                    )
                }
            }.use { scene ->
                repeat(times = FRAMES) { scene.render(nanoTime = it * FRAME_NANOS) }

                found = paintedIn(
                    pixels = scene
                        .render(nanoTime = FRAMES * FRAME_NANOS)
                        .toComposeImageBitmap()
                        .toPixelMap()
                )
            }
        }

        return found
    }

    /** Every group of rows with something painted, under the note's title. */
    private fun paintedIn(pixels: PixelMap): List<Painted> {
        val empty = pixels[0, HEIGHT - 1]

        val rows = (TEXT_TOP until HEIGHT).mapNotNull { y ->
            val columns = (0 until WIDTH).filter { x ->
                pixels[x, y] != empty
            }

            if (columns.isEmpty()) null else y to columns.first()..columns.last()
        }

        return rows.fold(initial = emptyList()) { groups, (y, columns) ->
            val last = groups.lastOrNull()

            if (last == null || last.rows.last != y - 1) {
                groups + Painted(
                    rows = y..y,
                    columns = columns
                )
            } else {
                groups.dropLast(n = 1) + Painted(
                    rows = last.rows.first..y,
                    columns = last
                        .columns
                        .union(other = columns)
                        .let {
                            it.min()..it.max()
                        }
                )
            }
        }
    }

    private companion object {
        const val FRAMES = 10
        const val FRAME_NANOS = 160_000_000L
        const val HEIGHT = 900
        const val LINE = "Next."
        const val TEXT_TOP = 110
        const val WIDTH = 800
        val LONG = "word ".repeat(n = 40).trim()
    }
}
