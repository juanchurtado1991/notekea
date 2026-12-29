package app.notekea.core.domain.files

import kotlin.test.Test
import kotlin.test.assertEquals

class TitleAsFileNameTest {
    // Cut in the middle of an emoji, the name kept half of it, which no disk writes.
    @Test
    fun `a title is cut before an emoji that does not fit whole, never inside it`() {
        assertEquals(
            listOf("Trip", "Trip 🏝"),
            listOf(6, 7).map { TitleAsFileName.of("Trip 🏝 plan", " ", it) }
        )
    }
}
