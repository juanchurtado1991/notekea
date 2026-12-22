package app.notekea.core.presentation.platform

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The window opens at one size for the welcome screen and the workspace, never beyond the screen's
 * usable area. The screen is given, so the result does not depend on the computer running the test (CI: the macOS
 * runner's screen is smaller than the window).
 */
class WindowSizesTest {
    @Test
    fun `the window opens at the workspace size, cut to a small screen, and as it is without a screen`() {
        assertEquals(
            listOf(
                DpSize(1440.dp, 900.dp),
                DpSize(1024.dp, 600.dp),
                DpSize(1440.dp, 900.dp)
            ),
            listOf(LARGE_SCREEN, SMALL_SCREEN, null).map {
                WindowSizes({ it }).initial
            }
        )
    }

    companion object {
        private val LARGE_SCREEN = DpSize(2560.dp, 1400.dp)
        private val SMALL_SCREEN = DpSize(1024.dp, 600.dp)
    }
}
