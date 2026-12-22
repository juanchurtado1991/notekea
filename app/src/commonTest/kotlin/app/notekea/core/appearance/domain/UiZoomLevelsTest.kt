package app.notekea.core.appearance.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class UiZoomLevelsTest {
    @Test
    fun `zoom steps by a tenth between its limits, and a stored value is rounded into them`() {
        assertEquals(
            listOf(1.1f, 0.9f, 1.6f, 0.8f, 1.2f, 0.8f),
            listOf(
                UiZoomLevels.larger(1f),
                UiZoomLevels.smaller(1f),
                UiZoomLevels.larger(1.6f),
                UiZoomLevels.smaller(0.8f),
                UiZoomLevels.clamp(1.2000001f),
                UiZoomLevels.clamp(0.2f)
            )
        )
    }
}
