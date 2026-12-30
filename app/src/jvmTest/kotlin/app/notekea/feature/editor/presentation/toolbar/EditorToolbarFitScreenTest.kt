package app.notekea.feature.editor.presentation.toolbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.SceneClock
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.clickDescription
import app.notekea.core.ui.clickText
import app.notekea.core.ui.descriptions
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.PropertyChoices
import kotlin.test.Test
import kotlin.test.assertEquals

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
