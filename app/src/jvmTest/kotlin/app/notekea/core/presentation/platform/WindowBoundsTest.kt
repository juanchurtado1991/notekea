package app.notekea.core.presentation.platform

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import app.notekea.core.appearance.domain.WindowBounds
import app.notekea.tree.domain.TreePreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The window comes back as it was left, on a screen that shows it (audit 48). */
class WindowBoundsTest {
    private val sizes = WindowSizes(
        { SCREEN_AREA },
        { listOf(SCREEN) }
    )

    @Test
    fun `the window comes back at its size and position, maximized if it was`() {
        assertEquals(
            listOf(
                WindowOpening(
                    WindowPlacement.Floating,
                    DpSize(900.dp, 700.dp),
                    WindowPosition.Absolute(40.dp, 60.dp)
                ),
                WindowOpening(
                    WindowPlacement.Maximized,
                    DpSize(900.dp, 700.dp),
                    WindowPosition.Absolute(40.dp, 60.dp)
                )
            ),
            listOf(
                sizes.opening(KEPT),
                sizes.opening(KEPT.copy(isMaximized = true))
            )
        )
    }

    @Test
    fun `a screen that is gone centers the window, and a size beyond the limits is brought back`() {
        val opening = sizes.opening(
            KEPT.copy(100, 5_000, xDp = 4_000, yDp = 60)
        )

        assertEquals(
            WindowOpening(
                WindowPlacement.Floating,
                DpSize(WindowSizes.MINIMUM.width, SCREEN_AREA.height),
                sizes.opening(null).position
            ),
            opening
        )
    }

    @Test
    fun `the minimum leaves a note its room and reaches the sidebar's overlay`() {
        assertTrue(WindowSizes.MINIMUM.width >= (NOTE_MIN_WIDTH_DP + RAIL_WIDTH_DP).dp)
        assertTrue(WindowSizes.MINIMUM.width < TreePreferences.SIDEBAR_OVERLAY_BELOW_DP.dp)
    }

    @Test
    fun `the window's state becomes what happened to it`() {
        val position = WindowPosition.Absolute(40.dp, 60.dp)

        val size = DpSize(900.dp, 700.dp)

        assertEquals(
            listOf(
                WindowBoundsIntent.OnFloating(KEPT),
                WindowBoundsIntent.OnMaximized,
                null
            ),
            listOf(
                WindowPlacement.Floating,
                WindowPlacement.Maximized,
                WindowPlacement.Fullscreen
            ).map { windowBoundsIntent(it, size, position) }
        )
    }

    @Test
    fun `the title says the active tab, the vault and the app`() {
        assertEquals(
            listOf("Arepas — Playground — Notekea", "Playground — Notekea", "Notekea"),
            listOf(
                WindowTitle.of("Playground", "Arepas"),
                WindowTitle.of("Playground", null),
                WindowTitle.of(null, null)
            )
        )
    }

    private companion object {
        const val NOTE_MIN_WIDTH_DP = 480
        const val RAIL_WIDTH_DP = 40
        val KEPT = WindowBounds(
            900,
            700,
            xDp = 40,
            yDp = 60,
            isMaximized = false
        )
        val SCREEN = DpRect(0.dp, 0.dp, 1920.dp, 1080.dp)
        val SCREEN_AREA = DpSize(1920.dp, 1040.dp)
    }
}
