package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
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

/** The page while the cursor goes from block to block: nothing jumps, and nothing comes a frame late. */
class EditorCursorMoveTest {
    private var frame = 0L

    // The list followed the text field's key, so the page jumped with the cursor.
    @Test
    fun `the page stays still when the cursor leaves the first block in view`() {
        val tall = (1..LINES).joinToString(separator = "\n") { "Line $it." }
        val note = "$tall\n\nLast in view.\n\n$tall"

        val painted = scene(note = note) { scene, buffer ->
            // The field is tall enough for its first line to go above the view and the rest to stay in it.
            go(scene = scene, buffer = buffer, to = 1)

            repeat(times = SCROLLS) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(x = 300f, y = 300f),
                    scrollDelta = Offset(x = 0f, y = 1f)
                )

                settle(scene = scene)
            }

            val before = pixels(scene = scene)

            go(
                scene = scene,
                buffer = buffer,
                to = note.indexOf(string = "Last in view")
            )

            before to pixels(scene = scene)
        }

        assertEquals(expected = 0, actual = different(painted = painted))
    }

    // A checkbox, a file's icon, a background and a code's colors came one frame after their text.
    @Test
    fun `a block is whole in the first frame the cursor is in it, and in the first it is not`() {
        val blocks = listOf(
            "- [ ] One\n- [x] Two",
            "> [!tip] A title\n> The text",
            "> A quote",
            "```kotlin\nval a = \"one\"\n```",
            "A file ![[menu.pdf]] here",
            "# A title"
        )

        val late = blocks.flatMap { block ->
            scene(note = "Next.\n\n$block\n\nNext.") { scene, buffer ->
                listOf("enters" to 8, "leaves" to 0).filter { (_, to) ->
                    buffer.edit { selection = TextRange(index = to) }
                    val first = pixels(scene = scene)
                    settle(scene = scene)
                    different(painted = first to pixels(scene = scene)) > 0
                }.map { (move, _) -> "$block: $move" }
            }
        }

        assertEquals(expected = emptyList(), actual = late)
    }

    private fun go(scene: ImageComposeScene, buffer: TextFieldState, to: Int) {
        buffer.edit { selection = TextRange(index = to) }
        settle(scene = scene)
    }

    private fun settle(scene: ImageComposeScene) = repeat(times = FRAMES) {
        frame += FRAME_NANOS
        scene.render(nanoTime = frame)
    }

    private fun pixels(scene: ImageComposeScene): IntArray {
        frame += FRAME_NANOS
        val image = scene.render(nanoTime = frame).toComposeImageBitmap()
        return IntArray(size = image.width * image.height).also { image.readPixels(buffer = it) }
    }

    private fun different(painted: Pair<IntArray, IntArray>): Int = painted.first.indices.count {
        painted.first[it] != painted.second[it]
    }

    private fun <T> scene(note: String, actions: (ImageComposeScene, TextFieldState) -> T): T {
        var result: Result<T>? = null

        UiThread.run {
            val buffer = TextFieldState(initialText = note, initialSelection = TextRange(index = 0))

            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = false) {
                    EditorContent(
                        state = EditorState(notePath = RelativePath(value = "Note.md")),
                        buffer = buffer,
                        platformConventions = PreviewPlatformConventions.linux,
                        onIntent = {}
                    )
                }
            }.use { scene ->
                settle(scene = scene)
                result = Result.success(value = actions(scene, buffer))
            }
        }

        return checkNotNull(value = result).getOrThrow()
    }

    private companion object {
        const val FRAMES = 12
        const val FRAME_NANOS = 16_000_000L
        const val HEIGHT = 500
        const val LINES = 12
        const val SCROLLS = 3
        const val WIDTH = 800
    }
}
