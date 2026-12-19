package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** Held-out web 5 (2026-12-15): the sites of a note from the web were left bare at its end, with nothing to open. */
class SiteLinksTest {
    private val pepper = ReadPage(
        address = "https://www.kardes.org/pimiento",
        text = "El pimiento."
    )
    private val basil = ReadPage(address = "https://kardes.org/albahaca", text = "La albahaca.")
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
            expected = listOf("Aleja pulgones ($link).", link, "- $link") + text.drop(n = 3),
            actual = SiteLinks.of(
                text = text.joinToString(separator = "\n"),
                pages = listOf(pepper)
            ).lines()
        )
    }

    @Test
    fun `of two pages of one site, it stays as written`() {
        assertEquals(
            expected = "kardes.org\n[[kardes.org]]",
            actual = SiteLinks.of(
                text = "kardes.org\n[[kardes.org]]",
                pages = listOf(pepper, basil)
            )
        )
    }
}
