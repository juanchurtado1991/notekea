package app.notekea.core.presentation.designsystem.components

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickDescription
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStrip
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStripItem
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.core.presentation.nodes
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The menu of every open tab, in a strip too narrow for them: it lists each tab, the open one selected (drawn in the
 * theme's accent), and picking another selects it.
 */
class AllTabsMenuScreenTest {
    private val clock = SceneClock(frames = 6)

    @Test
    fun `the menu lists every tab, marks the open one and selects the one picked`() {
        val picked = mutableListOf<Int>()
        var selected = emptyList<String>()

        UiThread.run {
            ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(density = 1f)) {
                NotekeaTheme(darkTheme = true) {
                    NotekeaTabStrip(
                        tabs = NAMES.mapIndexed { index, name ->
                            NotekeaTabStripItem(
                                key = "$index",
                                label = name,
                                icon = NotekeaIcons.Note
                            )
                        },
                        selectedIndex = OPEN,
                        isActive = true,
                        closeLabel = CLOSE,
                        onSelect = { picked += it },
                        onClose = {},
                        onDrop = { _, _ -> },
                        onReorder = { _, _ -> },
                        allTabsLabel = ALL_TABS
                    )
                }
            }.use { scene ->
                clock.settle(scene = scene)
                scene.clickDescription(description = ALL_TABS) { clock.settle(scene = scene) }
                selected = selectedTexts(scene = scene)

                scene.clickText(
                    text = NAMES[PICKED],
                    occurrence = 1
                ) { clock.settle(scene = scene) }
            }
        }

        assertEquals(
            expected = listOf(NAMES[OPEN], NAMES[OPEN]) to listOf(PICKED),
            actual = selected to picked
        )
    }

    // The names under each node a screen reader is told is selected: the strip's open tab, then the menu's row.
    private fun selectedTexts(scene: ImageComposeScene): List<String> = scene
        .nodes()
        .filter {
            it.config.getOrNull(SemanticsProperties.Selected) == true
        }
        .mapNotNull { node ->
            textsUnder(node = node).firstOrNull {
                it in NAMES
            }
        }

    private fun textsUnder(node: SemanticsNode): List<String> = node
        .config
        .getOrNull(SemanticsProperties.Text)
        .orEmpty()
        .map { it.text } +
        node.children.flatMap { textsUnder(node = it) }

    private companion object {
        const val ALL_TABS = "All open tabs"
        const val CLOSE = "Close tab"
        const val HEIGHT = 500
        const val OPEN = 3
        const val PICKED = 5
        const val WIDTH = 420

        val NAMES = listOf(
            "Impacto en empresas paraguayas",
            "Economía",
            "Nuevas directrices del gobierno",
            "Perspectivas económicas 2026-2027",
            "Crisis de Ueno Bank",
            "Jedi Survivor es DEMASIADO Bueno para ser de EA"
        )
    }
}
