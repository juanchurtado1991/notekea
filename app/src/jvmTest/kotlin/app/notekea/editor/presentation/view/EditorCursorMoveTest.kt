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
        val tall = (1..LINES).joinToString("\n") { "Line $it." }
        val note = "$tall\n\nLast in view.\n\n$tall"

        val painted = scene(note) { scene, buffer ->
            // The field is tall enough for its first line to go above the view and the rest to stay in it.
            go(scene, buffer, 1)

            repeat(SCROLLS) {
                scene.sendPointerEvent(
                    PointerEventType.Scroll,
                    Offset(300f, 300f),
                    Offset(0f, 1f)
                )

                settle(scene)
            }

            val before = pixels(scene)

            go(
                scene,
                buffer,
                note.indexOf("Last in view")
            )

            before to pixels(scene)
        }

        assertEquals(0, different(painted))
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
            scene("Next.\n\n$block\n\nNext.") { scene, buffer ->
                listOf("enters" to 8, "leaves" to 0)
                    .filter { (_, to) ->
                        buffer.edit { selection = TextRange(to) }
                        val first = pixels(scene)
                        settle(scene)
                        different(painted = first to pixels(scene)) > 0
                    }.map { (move, _) -> "$block: $move" }
            }
        }

        assertEquals(emptyList(), late)
    }

    private fun go(scene: ImageComposeScene, buffer: TextFieldState, to: Int) {
        buffer.edit { selection = TextRange(to) }
        settle(scene)
    }

    private fun settle(scene: ImageComposeScene) = repeat(FRAMES) {
        frame += FRAME_NANOS
        scene.render(frame)
    }

    private fun pixels(scene: ImageComposeScene): IntArray {
        frame += FRAME_NANOS
        val image = scene.render(frame).toComposeImageBitmap()
        return IntArray(size = image.width * image.height).also { image.readPixels(it) }
    }

    private fun different(painted: Pair<IntArray, IntArray>): Int = painted.first.indices.count {
        painted.first[it] != painted.second[it]
    }

    private fun <T> scene(note: String, actions: (ImageComposeScene, TextFieldState) -> T): T {
        var result: Result<T>? = null

        UiThread.run {
            val buffer = TextFieldState(note, TextRange(0))

            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(RelativePath("Note.md")),
                        buffer,
                        PreviewPlatformConventions.linux,
                        {}
                    )
                }
            }.use { scene ->
                settle(scene)
                result = Result.success(actions(scene, buffer))
            }
        }

        return checkNotNull(result).getOrThrow()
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
