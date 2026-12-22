package app.notekea.search.presentation.switcher

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.SceneClock
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.click
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The palette rendered headless and clicked like a user would, in every state it can show. Every scene runs on the AWT
 * event thread, as in the app: Compose may resume effects there, and a scene measured from another thread then fails
 * with a multithreaded access error in whichever test runs next ([UiThread]).
 */
class QuickSwitcherContentTest {
    // A few frames, so the field takes focus and the list scrolls to the selection.
    private val clock = SceneClock()
    private val intents = mutableListOf<QuickSwitcherIntent>()
    private val state = mutableStateOf(QuickSwitcherPreviewData.notes())

    @Test
    fun `clicking a result opens it and clicking outside the palette closes it`() {
        UiThread.run {
            palette(height = WINDOW_HEIGHT).use { scene ->
                clock.settle(scene)

                scene.click(Offset(ROW_X, SECOND_ROW_Y)) { clock.render(scene) }

                scene.click(Offset(OUTSIDE_X, OUTSIDE_Y)) { clock.render(scene) }
            }
        }

        assertEquals(
            listOf(
                QuickSwitcherIntent.OnRowClick(
                    RelativePath("Recipes/Café con leche.md")
                ),
                QuickSwitcherIntent.OnClose
            ),
            intents
        )
    }

    @Test
    fun `clicking the other mode switches to it, and the one shown does nothing`() {
        UiThread.run {
            palette(height = WINDOW_HEIGHT).use { scene ->
                clock.settle(scene)
                scene.clickText("Notes") { clock.render(scene) }
                scene.clickText("Content") { clock.render(scene) }
            }
        }

        assertEquals(listOf<QuickSwitcherIntent>(QuickSwitcherIntent.OnModeSwitch), intents)
    }

    @Test
    fun `the selected result is scrolled into view in a short window`() {
        val rows = (1..LONG_LIST).map {
            QuickSwitcherRow(RelativePath("Note $it.md"), "Note $it")
        }

        state.value = QuickSwitcherState(
            true,
            query = "note",
            rows = rows,
            selectedIndex = rows.lastIndex
        )

        UiThread.run {
            palette(height = SHORT_WINDOW_HEIGHT).use { scene ->
                clock.settle(scene)

                scene.click(Offset(ROW_X, SHORT_WINDOW_LAST_ROW_Y)) { clock.render(scene) }
            }
        }

        assertEquals(
            listOf<QuickSwitcherIntent>(
                QuickSwitcherIntent.OnRowClick(rows.last().path)
            ),
            intents
        )
    }

    @Test
    fun `every state renders, switching between them while shown`() {
        val states = listOf(
            QuickSwitcherPreviewData.notes(),
            QuickSwitcherPreviewData.content().copy(isSearching = true),
            QuickSwitcherPreviewData.content(),
            QuickSwitcherState(true, query = "zzz"),
            QuickSwitcherState(true, QuickSwitcherMode.CONTENT),
            QuickSwitcherState(true),
            QuickSwitcherState(true, query = "corn", hasUnexpectedError = true),
            QuickSwitcherState()
        )

        UiThread.run {
            palette(height = WINDOW_HEIGHT).use { scene ->
                states.forEach { next ->
                    state.value = next
                    clock.render(scene)
                }
            }
        }

        assertEquals(emptyList<QuickSwitcherIntent>(), intents)
    }

    private fun palette(height: Int): ImageComposeScene = ImageComposeScene(
        WINDOW_WIDTH,
        height,
        Density(DENSITY)
    ) {
        NotekeaTheme(false) {
            QuickSwitcherContent(
                state.value,
                { intents += it }
            )
        }
    }

    companion object {
        private const val DENSITY = 1.5f
        private const val LONG_LIST = 10
        private const val OUTSIDE_X = 1_000f
        private const val OUTSIDE_Y = 700f
        private const val ROW_X = 500f
        private const val SECOND_ROW_Y = 360f
        private const val SHORT_WINDOW_HEIGHT = 420
        private const val SHORT_WINDOW_LAST_ROW_Y = 380f
        private const val WINDOW_HEIGHT = 780
        private const val WINDOW_WIDTH = 1_140
    }
}
