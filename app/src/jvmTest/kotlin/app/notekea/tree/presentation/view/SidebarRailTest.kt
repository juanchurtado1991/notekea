package app.notekea.tree.presentation.view

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tool rail and the sidebar header, as in Android Studio: the rail's Search, Files and side panel, its views under
 * a line (Today, tasks, graph, queries, study), Open another vault and Settings work with the sidebar shown or hidden,
 * and the header expands, collapses and minimizes.
 */
class SidebarRailTest {
    @Test
    fun `the rail's buttons work with the sidebar shown or hidden, and the header expands, collapses and minimizes`() {
        val shown = clicks(
            false,
            RAIL + HEADER
        )

        val hidden = clicks(true, RAIL)

        val railIntents = listOf<Any>(
            SEARCH,
            VaultTreeIntent.OnSidebarToggle,
            SIDE_PANEL,
            VaultTreeIntent.OnTodayClick,
            TASKS,
            STUDY,
            CHARTS,
            QUERY,
            SUGGESTIONS,
            SWITCH_VAULT,
            SETTINGS
        )

        assertEquals(
            (
                railIntents + listOf(
                    VaultTreeIntent.OnExpandAll,
                    VaultTreeIntent.OnCollapseAll,
                    VaultTreeIntent.OnSidebarToggle
                )
            ) to railIntents,
            shown to hidden
        )
    }

    private fun clicks(isCollapsed: Boolean, positions: List<Offset>): List<Any> {
        val intents = mutableListOf<Any>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    VaultTreeContent(
                        if (isCollapsed) TreePreviewData.sidebarHiddenState() else TreePreviewData.state(),
                        TreePreviewData.VAULT_NAME,
                        { intents += it },
                        SidebarRailActions(
                            { intents += SEARCH },
                            { intents += QUERY },
                            { intents += TASKS },
                            { intents += STUDY },
                            { intents += CHARTS },
                            { intents += SUGGESTIONS },
                            onSidePanelToggle = { intents += SIDE_PANEL },
                            onSwitchVault = { intents += SWITCH_VAULT },
                            onSettings = { intents += SETTINGS }
                        )
                    ) {}
                }
            }.use { scene ->
                scene.render(0L)

                positions.forEachIndexed { index, position ->
                    scene.sendPointerEvent(PointerEventType.Press, position)

                    scene.sendPointerEvent(
                        PointerEventType.Release,
                        position
                    )

                    scene.render((index + 1) * FRAME_NANOS)
                }
            }
        }

        return intents
    }

    companion object {
        private const val FRAME_NANOS = 16_000_000L
        private const val HEIGHT = 452
        private const val WIDTH = 1000
        private val HEADER = listOf(
            Offset(307f, 26f),
            Offset(335f, 26f),
            Offset(363f, 26f)
        )
        private const val CHARTS = "charts"
        private const val QUERY = "query"
        private const val SEARCH = "search"
        private const val SETTINGS = "settings"
        private const val SIDE_PANEL = "side panel"
        private const val SWITCH_VAULT = "switch vault"
        private const val TASKS = "tasks"
        private const val STUDY = "study"
        private const val SUGGESTIONS = "suggestions"
        private val RAIL_ROWS = listOf(57f, 89f, 122f, 167f, 200f, 232f, 265f, 297f, 330f, 398f, 430f)
        private val RAIL = RAIL_ROWS.map { Offset(20f, it) }
    }
}
