package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** The words in brackets a text leaves to fill, never inside code. */
class PlaceholdersTest {
    // The sixth review of 2026-12-20: code of two backticks that holds one is code whole, as core reads it.
    @Test
    fun `words in brackets in code of any run of backticks are no slot`() {
        assertEquals(
            expected = listOf(null, null, "[Sowing Month]"),
            actual = listOf("Plant in `` `[Sowing Month]` ``", "Plant in `[Sowing Month]`", "Plant in [Sowing Month]")
                .map { Placeholders.slotIn(text = it, sources = emptyList()) }
        )
    }
}
