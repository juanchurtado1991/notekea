package app.notekea.editor.presentation.toolbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.descriptions
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyChoices
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The editor toolbar in a narrow editor, rendered headless: it stays one line, and the buttons that
 * do not fit open from More, where they still work.
 */
class EditorToolbarFitScreenTest {
    private val clock = SceneClock(frameNanos = SceneClock.MENU_FRAME_NANOS)

    @Test
    fun `a narrow toolbar moves the links, lists and template into More, where they still work`() {
        val intents = mutableListOf<EditorIntent>()
        var buttons = emptyList<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    Box(Modifier.width(TOOLBAR_WIDTH_DP.dp)) {
                        EditorToolbar(
                            false,
                            emptySet(),
                            PropertyChoices(),
                            PreviewPlatformConventions.linux,
                            { intents += it }
                        )
                    }
                }
            }.use { scene ->
                clock.settle(scene)
                buttons = scene.descriptions()
                scene.clickDescription(MORE) { clock.settle(scene) }
                scene.clickText(TEMPLATE) { clock.settle(scene) }
            }
        }

        assertEquals(
            Triple(false, false, listOf<EditorIntent>(EditorIntent.OnTemplateRequest)),
            Triple(LINK in buttons, TEMPLATE in buttons, intents)
        )
    }

    companion object {
        private const val HEIGHT = 600
        private const val LINK = "Link to a note"
        private const val MORE = "More"
        private const val TEMPLATE = "Insert template"
        private const val TOOLBAR_WIDTH_DP = 300
        private const val WIDTH = 700
    }
}
