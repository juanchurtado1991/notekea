package app.notekea.chat.domain.prompt

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 33 (batches 13 to 17, 2026-12-12): "sugiéreme una mejor forma de organizar Meetings" was answered with a
 * layout of the whole vault, moving Vendor call into Meetings, where it already was. A folder named is laid out alone.
 */
class OverviewOneFolderTest {
    @Test
    fun `a layout asked for one folder is of that folder only`() {
        val asked = OverviewPrompt
            .messages(
                question = "sugiéreme una mejor forma de organizar Meetings",
                notes = emptyList()
            )
            .first()
            .text

        assertEquals(
            expected = true,
            actual = "When the message names one folder, lay out that folder only" in asked
        )
    }
}
