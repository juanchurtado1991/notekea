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
            RelativePath(NOTE),
            properties = FrontmatterContent.Invalid(2),
            propertiesSource = BROKEN_SOURCE
        )

        UiThread.run {
            scene(intents = intents, state = state).use { scene ->
                clock.settle(scene)
                click(scene, BROKEN_SOURCE_END)
                type(scene, TYPED)
                click(scene, BODY_TEXT)
            }
        }

        assertEquals(
            listOf(
                PropertyIntent.OnSourceEdit(
                    RelativePath(NOTE),
                    BROKEN_SOURCE + TYPED
                ),
                PropertyIntent.OnSourceCommit(
                    RelativePath(NOTE),
                    BROKEN_SOURCE + TYPED
                )
            ),
            intents.filterIsInstance<PropertyIntent>()
        )
    }

    private fun scene(
        intents: MutableList<EditorIntent>,
        state: EditorState
    ) = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
        NotekeaTheme(false) {
            EditorContent(
                state,
                TextFieldState(BODY),
                PreviewPlatformConventions.linux,
                { intents += it }
            )
        }
    }

    private fun click(scene: ImageComposeScene, position: Offset) {
        scene.sendPointerEvent(PointerEventType.Move, position)
        scene.sendPointerEvent(PointerEventType.Press, position)
        scene.sendPointerEvent(PointerEventType.Release, position)
        clock.settle(scene)
    }

    @OptIn(InternalComposeUiApi::class)
    private fun type(scene: ImageComposeScene, text: String) {
        text.forEach { char ->
            val typed = AwtKeyEvent(JPanel(), AwtKeyEvent.KEY_TYPED, 0L, 0, AwtKeyEvent.VK_UNDEFINED, char)

            scene.sendKeyEvent(
                KeyEvent(
                    Key.Unknown,
                    KeyEventType.Unknown,
                    char.code,
                    nativeEvent = typed
                )
            )

            clock.settle(scene)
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
        private val BODY_TEXT = Offset(200f, 345f)
        private val BROKEN_SOURCE_END = Offset(600f, 215f)
    }
}
