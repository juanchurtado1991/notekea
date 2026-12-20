package app.notekea.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals

class TwoDigitsTest {
    @Test
    fun `a number is written with two digits at least`() {
        assertEquals(
            expected = listOf("00", "07", "12", "2026"),
            actual = listOf(0, 7, 12, 2026).map { it.twoDigits() }
        )
    }
}
