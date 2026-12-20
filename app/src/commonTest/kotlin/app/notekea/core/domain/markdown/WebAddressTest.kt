package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** The addresses a link takes, and the ones that are links alone in a text. */
class WebAddressTest {
    @Test
    fun `an address is made whole, and one that leads nowhere is refused`() {
        val typed = listOf(
            " https://example.com/a?b=1#c ",
            "example.com",
            "localhost:3000/x",
            "mailto:ana@example.com",
            "obsidian://open?vault=a",
            "https://example.com \"The site\"",
            "",
            "https://",
            "kotlin",
            "two words",
            "https://example.com and more",
            "javascript:alert(1)"
        )

        assertEquals(
            expected = listOf(
                "https://example.com/a?b=1#c",
                "https://example.com",
                "https://localhost:3000/x",
                "mailto:ana@example.com",
                "obsidian://open?vault=a",
                "https://example.com \"The site\""
            ) + List(size = 6) { null },
            actual = typed.map { WebAddress.completed(typed = it) }
        )
    }

    @Test
    fun `an address alone ends before the punctuation after it, and keeps its own brackets`() {
        val text = "See https://a.org, (https://b.org/x_(y)). **https://c.org** xhttps://d.org"

        assertEquals(
            expected = listOf("https://a.org", "https://b.org/x_(y)", "https://c.org"),
            actual = WebAddress.BARE
                .findAll(input = text)
                .map { it.value }
                .toList()
        )
    }

    @Test
    fun `an address loses its fragment, and a fragment alone leads nowhere else`() {
        assertEquals(
            expected = listOf("https://a.com/p", "https://a.com/p"),
            actual = listOf("https://a.com/p#History", "https://a.com/p").map {
                WebAddress.withoutFragment(address = it)
            }
        )

        assertEquals(
            expected = listOf(true, false),
            actual = listOf("#top", "https://a.com/#top").map {
                WebAddress.isFragmentOnly(href = it)
            }
        )
    }

    // The seventh review of 2026-12-20: any `<…>` with no blank was an autolink, so `<#tag<x>` hid its tag.
    @Test
    fun `an autolink is CommonMark's, a scheme of two characters or more or an e-mail address`() {
        val written =
            listOf("<https://x.com>", "<mailto:a@b.c>", "<a@b.co>", "<ab:y>", "<x:y>", "<b>", "<#tag<x>")

        assertEquals(
            expected = listOf("https://x.com", "mailto:a@b.c", "a@b.co", "ab:y", null, null, null),
            actual = written.map {
                WebAddress.BRACKETED_ANY
                    .find(input = it)
                    ?.groupValues
                    ?.get(index = 1)
            }
        )
    }
}
