package app.notekea.feature.cards.domain.making

import kotlin.test.Test
import kotlin.test.assertEquals

class LongNumberTest {
    @Test
    fun `numbers joined by commas are one word however many they are`() {
        val row = "1" + ",5".repeat(100_000)
        assertEquals(listOf(row), CardWords.of(row, true))
    }
}
