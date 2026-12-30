package app.notekea.feature.editor.presentation.properties

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.click
import app.notekea.core.ui.headlessScene
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.model.PropertyIntent
import app.notekea.feature.editor.presentation.view.EditorContent
import java.awt.event.KeyEvent as AwtKeyEvent
import javax.swing.JPanel
import kotlin.test.Test
import kotlin.test.assertEquals

class PropertiesSourceScreenTest {
    private val clock = SceneClock()

    @Test
    fun `typing in the source sends each change, and clicking the note's text saves it`() {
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

                assertEquals(
                    listOf(
                        PropertyIntent.OnSourceEdit(RelativePath(NOTE), BROKEN_SOURCE + TYPED),
                        EditorIntent.OnFocusLost
                    ),
                    intents.filter { it is PropertyIntent || it == EditorIntent.OnFocusLost }
                )
            }
        }
    }

    private fun scene(
        intents: MutableList<EditorIntent>,
        state: EditorState
    ) = headlessScene(WIDTH, HEIGHT, Density(1f)) {
        NotekeaTheme(false) {
            EditorContent(
                state,
                TextFieldState(BODY),
                PreviewPlatformConventions.linux,
                { intents += it }
            )
        }
    }

    private fun click(scene: ImageComposeScene, position: Offset) = scene.click(position) { clock.settle(scene) }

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
        private const val BODY = "# Steps\n\nMix the flour.\n"
        private const val BROKEN_SOURCE = "title: Broken on purpose\nthis line is not a property"
        private const val HEIGHT = 520
        private const val NOTE = "Recipes/Arepas.md"
        private const val TYPED = "!"
        private const val WIDTH = 900
        private val BODY_TEXT = Offset(200f, 369f)
        private val BROKEN_SOURCE_END = Offset(600f, 239f)
    }
}
