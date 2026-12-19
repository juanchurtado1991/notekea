package app.notekea.chat.domain.tools.lookup

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite 40, batch 20u: asked whether the kitchen renovation is still on hold, the 12B said its status and left out
 * the callout it waits on. A callout reads as its title and its lines.
 */
class CalloutTextTest {
    @Test
    fun `a callout reads as its title, a colon and its lines`() {
        val note = listOf(
            "# Kitchen renovation",
            "",
            "> [!warning] Waiting",
            "> Nothing starts before the vendor confirms",
            "> the counters.",
            "",
            "> [!summary]",
            "> The launch is planned.",
            "",
            "> A quote stays a quote."
        ).joinToString(separator = "\n")

        assertEquals(
            expected = listOf(
                "# Kitchen renovation",
                "",
                "Waiting: Nothing starts before the vendor confirms the counters.",
                "",
                "Summary: The launch is planned.",
                "",
                "> A quote stays a quote."
            ).joinToString(separator = "\n"),
            actual = CalloutText.plain(text = note)
        )
    }
}
