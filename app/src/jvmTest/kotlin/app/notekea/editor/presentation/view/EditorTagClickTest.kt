package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A `#tag` of a drawn block, rendered headless and clicked: it asks to search the tag. The renderer parses in the
 * background, so the scene renders a few frames with short pauses first; it runs on the AWT event thread, as in the
 * app (`ARCHITECTURE.md` §8).
 */
class EditorTagClickTest {
    @Test
    fun `clicking a tag of a block the cursor is not in asks to search it`() {
        val intents = mutableListOf<EditorIntent>()

        UiThread.run {
            ImageComposeScene(
                width = WINDOW_WIDTH,
                height = WINDOW_HEIGHT,
                density = Density(DENSITY)
            ) {
                NotekeaTheme(false) {
                    EditorContent(
                        EditorState(RelativePath(NOTE)),
                        TextFieldState(
                            BODY,
                            TextRange(0)
                        ),
                        PreviewPlatformConventions.linux,
                        { intents += it }
                    )
                }
            }.use { scene ->
                repeat(PARSE_FRAMES) { frame ->
                    scene.render(frame * FRAME_NANOS)
                    Thread.sleep(PARSE_PAUSE_MILLIS)
                }

                scene.sendPointerEvent(PointerEventType.Press, TAG_POSITION)

                scene.sendPointerEvent(
                    PointerEventType.Release,
                    TAG_POSITION
                )

                scene.render(PARSE_FRAMES * FRAME_NANOS)
            }
        }

        assertEquals(
            listOf<EditorIntent>(EditorIntent.OnTagClick("recipe")),
            intents
        )
    }

    companion object {
        private const val BODY = "# Arepas\n\nServe hot. #recipe\n"
        private const val DENSITY = 1.5f
        private const val FRAME_NANOS = 16_000_000L
        private const val NOTE = "Recipes/Arepas.md"
        private const val PARSE_FRAMES = 10
        private const val PARSE_PAUSE_MILLIS = 30L
        private const val WINDOW_HEIGHT = 500
        private const val WINDOW_WIDTH = 900
        private val TAG_POSITION = Offset(225f, 315f)
    }
}
