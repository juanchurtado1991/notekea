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

    // Batch 18y: "resúmeme todo el vault en pocas líneas" copied each note's first words out (fresh 19), and "how
    // would u organize them" kept every folder, Home among them, and changed none (held-out 14). A layout told
    // the app's findings, unasked (suite3 32, batch 18z).
    @Test
    fun `an overview tells each note in its own words, and a layout makes a change`() {
        val asked = OverviewPrompt
            .messages(question = "resúmeme todo el vault", notes = emptyList())
            .first()
            .text

        assertEquals(
            expected = List(size = 8) { true },
            actual = listOf(
                "never the map's words copied out" in asked,
                "by the property's own name as the map gives it" in asked,
                "asked for a few lines" in asked,
                "nor a fault or a disagreement the app did not find" in asked,
                "at least one change the map shows is worth making" in asked,
                "only the notes that would change folder" in asked,
                "the notes at the root are notes, never folders" in asked,
                "never folders, and what the app found below is not told" in asked
            )
        )
    }
}
