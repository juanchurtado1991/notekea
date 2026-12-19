package app.notekea.editor.presentation.sidepanel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import app.notekea.connections.domain.NoteMentions
import app.notekea.connections.presentation.ConnectionActions
import app.notekea.connections.presentation.NoteMentionsState
import app.notekea.connections.presentation.RelatedNotesState
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.notes.domain.sidepanel.ConnectionsTab
import app.notekea.core.notes.domain.sidepanel.SidePanelMode
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.core.notes.domain.sidepanel.SidePanelSection
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.texts
import app.notekea.editor.presentation.model.EditorPreviewData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The side panel as an inspector, rendered headless: Note info's header folds it, Chat is chosen and the minimize
 * button hides the panel.
 */
class SidePanelScreenTest {
    private val clock = SceneClock()

    @Test
    fun `Note info's header folds it, Chat is chosen, and the panel is minimized`() {
        val actions = mutableListOf<Any>()

        UiThread.run {
            scene(actions = actions).use { scene ->
                clock.settle(scene = scene)
                scene.clickText(text = "Note info") { clock.settle(scene = scene) }
                scene.clickText(text = "Chat") { clock.settle(scene = scene) }

                scene.clickDescription(description = "Minimize side panel") {
                    clock.settle(scene = scene)
                }
            }
        }

        assertEquals(
            expected = listOf<Any>(SidePanelSection.NOTE_INFO, SidePanelMode.CHAT, HIDDEN),
            actual = actions
        )
    }

    @Test
    fun `Chat fills the panel with the chat, without the inspector's sections`() {
        var texts = emptyList<String>()

        UiThread.run {
            scene(actions = mutableListOf(), mode = SidePanelMode.CHAT).use { scene ->
                clock.settle(scene = scene)
                texts = scene.texts()
            }
        }

        assertEquals(
            expected = listOf(true, false),
            actual = listOf(CHAT_TEXT in texts, "Note info" in texts)
        )
    }

    private fun scene(
        actions: MutableList<Any>,
        mode: SidePanelMode = SidePanelMode.INSPECTOR
    ) = ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
        NotekeaTheme(darkTheme = false) {
            SidePanel(
                preferences = SidePanelPreferences(mode = mode),
                platformConventions = PreviewPlatformConventions.linux,
                actions = SidePanelActions(
                    onModeSelect = { actions += it },
                    onSectionToggle = { actions += it },
                    onHide = { actions += HIDDEN }
                ),
                info = EditorPreviewData.info,
                chat = { Text(text = CHAT_TEXT) }
            )
        }
    }

    companion object {
        private const val CHAT_TEXT = "The chat"
        private const val HEIGHT = 560
        private const val HIDDEN = "hidden"
        private const val WIDTH = 340
    }
}
