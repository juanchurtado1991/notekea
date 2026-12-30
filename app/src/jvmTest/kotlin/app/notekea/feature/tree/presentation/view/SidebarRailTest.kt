package app.notekea.feature.tree.presentation.view

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.ui.UiThread
import app.notekea.core.ui.headlessScene
import app.notekea.feature.tree.presentation.model.TreePreviewData
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

class SidebarRailTest {
    @Test
    fun `the rail's buttons work with the sidebar shown or hidden, and the header expands, collapses and minimizes`() {
        val shown = clicks(false, RAIL + HEADER)

        val hidden = clicks(true, RAIL)

        val railIntents = listOf<Any>(
            SEARCH,
            VaultTreeIntent.OnSidebarToggle,
            SIDE_PANEL,
            VaultTreeIntent.OnTodayClick,
            TASKS,
            MEETINGS,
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
            headlessScene(width = WIDTH, height = HEIGHT, density = Density(1f)) {
                NotekeaTheme(false) {
                    VaultTreeContent(
                        if (isCollapsed) TreePreviewData.sidebarHiddenState() else TreePreviewData.state(),
                        TreePreviewData.VAULT_NAME,
                        { intents += it },
                        SidebarRailActions(
                            { intents += SEARCH },
                            { intents += QUERY },
                            { intents += TASKS },
                            { intents += MEETINGS },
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

                    scene.sendPointerEvent(PointerEventType.Release, position)

                    scene.render((index + 1) * FRAME_NANOS)
                }
            }
        }

        return intents
    }

    companion object {
        private const val FRAME_NANOS = 16_000_000L
        private const val HEIGHT = 485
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
        private const val MEETINGS = "meetings"
        private const val STUDY = "study"
        private const val SUGGESTIONS = "suggestions"
        private val RAIL_ROWS = listOf(57f, 89f, 122f, 167f, 200f, 232f, 265f, 297f, 330f, 362f, 431f, 463f)
        private val RAIL = RAIL_ROWS.map { Offset(20f, it) }
    }
}
