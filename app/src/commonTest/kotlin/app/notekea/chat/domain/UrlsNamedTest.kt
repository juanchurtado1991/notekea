package app.notekea.chat.domain

import app.notekea.chat.domain.plan.UrlsNamed
import kotlin.test.Test
import kotlin.test.assertEquals

/** The addresses a request writes, without what ends its sentence: a pasted "…" left the page refused. */
class UrlsNamedTest {
    @Test
    fun `an address keeps none of the punctuation or ellipsis written after it`() {
        assertEquals(
            expected = listOf(
                "https://kotlinlang.org/docs/kmp-overview.html",
                "https://x.com/a",
                "https://x.com/b"
            ),
            actual = UrlsNamed.writtenIn(
                text = "https://kotlinlang.org/docs/kmp-overview.html… and https://x.com/a. or (https://x.com/b)"
            )
        )
    }

    // The code review of 2026-12-01: a closing bracket the address itself opens was cut as the sentence's.
    @Test
    fun `an address keeps a closing bracket it opens itself`() {
        assertEquals(
            expected = listOf(
                "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
                "https://en.wikipedia.org/wiki/Dune_(novel)"
            ),
            actual = UrlsNamed.writtenIn(
                text = "Clip https://en.wikipedia.org/wiki/Kotlin_(programming_language). " +
                    "And (see https://en.wikipedia.org/wiki/Dune_(novel))."
            )
        )
    }
}
