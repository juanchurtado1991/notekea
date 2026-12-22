package app.notekea.chat.domain.tools.lookup

import kotlin.test.Test
import kotlin.test.assertEquals

/** A callout reads as its title and its lines. */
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
        ).joinToString("\n")

        assertEquals(
            listOf(
                "# Kitchen renovation",
                "",
                "Waiting: Nothing starts before the vendor confirms the counters.",
                "",
                "Summary: The launch is planned.",
                "",
                "> A quote stays a quote."
            ).joinToString("\n"),
            CalloutText.plain(note)
        )
    }
}
