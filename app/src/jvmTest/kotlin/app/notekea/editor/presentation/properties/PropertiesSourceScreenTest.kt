package app.notekea.editor.presentation.properties

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.view.EditorContent
import javax.swing.JPanel
import kotlin.test.Test
import kotlin.test.assertEquals
import java.awt.event.KeyEvent as AwtKeyEvent

/** The properties' source, rendered headless: typing sends each change, and clicking the note's text commits it. */
class PropertiesSourceScreenTest {
    private val clock = SceneClock()

    @Test
    fun `typing in the source sends each change, and clicking the note's text commits it`() {
        val intents = mutableListOf<EditorIntent>()

        val state = EditorState(
            notePath = RelativePath(value = NOTE),
            properties = FrontmatterContent.Invalid(line = 2),
            propertiesSource = BROKEN_SOURCE
        )

        UiThread.run {
            scene(intents = intents, state = state).use { scene ->
                clock.settle(scene = scene)
                click(scene = scene, position = BROKEN_SOURCE_END)
                type(scene = scene, text = TYPED)
                click(scene = scene, position = BODY_TEXT)
            }
        }

        assertEquals(
            expected = listOf(
                PropertyIntent.OnSourceEdit(
                    path = RelativePath(value = NOTE),
                    yaml = BROKEN_SOURCE + TYPED
                ),
                PropertyIntent.OnSourceCommit(
                    path = RelativePath(value = NOTE),
                    yaml = BROKEN_SOURCE + TYPED
                )
            ),
            actual = intents.filterIsInstance<PropertyIntent>()
        )
    }

    private fun scene(
        intents: MutableList<EditorIntent>,
        state: EditorState
    ) = ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
        NotekeaTheme(darkTheme = false) {
            EditorContent(
                state = state,
                buffer = TextFieldState(initialText = BODY),
                platformConventions = PreviewPlatformConventions.linux,
                onIntent = { intents += it }
            )
        }
    }

    private fun click(scene: ImageComposeScene, position: Offset) {
        scene.sendPointerEvent(eventType = PointerEventType.Move, position = position)
        scene.sendPointerEvent(eventType = PointerEventType.Press, position = position)
        scene.sendPointerEvent(eventType = PointerEventType.Release, position = position)
        clock.settle(scene = scene)
    }

    @OptIn(InternalComposeUiApi::class)
    private fun type(scene: ImageComposeScene, text: String) {
        text.forEach { char ->
            val typed =
                AwtKeyEvent(JPanel(), AwtKeyEvent.KEY_TYPED, 0L, 0, AwtKeyEvent.VK_UNDEFINED, char)

            scene.sendKeyEvent(
                event = KeyEvent(
                    key = Key.Unknown,
                    type = KeyEventType.Unknown,
                    codePoint = char.code,
                    nativeEvent = typed
                )
            )

            clock.settle(scene = scene)
        }
    }

    companion object {
        // Not the note's name: that first heading would hide while the cursor is elsewhere.
        private const val BODY = "# Steps\n\nMix the flour.\n"
        private const val BROKEN_SOURCE = "title: Broken on purpose\nthis line is not a property"
        private const val HEIGHT = 520
        private const val NOTE = "Recipes/Arepas.md"
        private const val TYPED = "!"
        private const val WIDTH = 900
        private val BODY_TEXT = Offset(x = 200f, y = 345f)
        private val BROKEN_SOURCE_END = Offset(x = 600f, y = 215f)
    }
}
