package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** Held-out web 5 (2026-12-15): the sites of a note from the web were left bare at its end, with nothing to open. */
class SiteLinksTest {
    private val pepper = ReadPage(
        "https://www.kardes.org/pimiento",
        "El pimiento."
    )
    private val basil = ReadPage("https://kardes.org/albahaca", "La albahaca.")
    private val link = "[kardes.org](https://www.kardes.org/pimiento)"

    @Test
    fun `a site written as a note or alone on its line links its page, not inside a sentence nor another's`() {
        val text = listOf(
            "Aleja pulgones ([[kardes.org]]).",
            "kardes.org",
            "- www.kardes.org",
            "Lo dice kardes.org",
            "otro.org",
            "[[Arepas]]"
        )

        assertEquals(
            listOf("Aleja pulgones ($link).", link, "- $link") + text.drop(3),
            SiteLinks
                .of(
                    text.joinToString("\n"),
                    listOf(pepper)
                ).lines()
        )
    }

    @Test
    fun `of two pages of one site, it stays as written`() {
        assertEquals(
            "kardes.org\n[[kardes.org]]",
            SiteLinks.of(
                "kardes.org\n[[kardes.org]]",
                listOf(pepper, basil)
            )
        )
    }
}
