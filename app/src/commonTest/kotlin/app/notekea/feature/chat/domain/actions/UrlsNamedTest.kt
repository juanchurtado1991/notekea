package app.notekea.feature.chat.domain.actions

import kotlin.test.Test
import kotlin.test.assertEquals

class UrlsNamedTest {
    @Test
    fun `an address keeps none of the punctuation or ellipsis written after it`() {
        assertEquals(
            listOf(
                "https://kotlinlang.org/docs/kmp-overview.html",
                "https://x.com/a",
                "https://x.com/b"
            ),
            UrlsNamed.writtenIn(
                "https://kotlinlang.org/docs/kmp-overview.html… and https://x.com/a. or (https://x.com/b)"
            )
        )
    }

    @Test
    fun `an address keeps a closing bracket it opens itself`() {
        assertEquals(
            listOf(
                "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
                "https://en.wikipedia.org/wiki/Dune_(novel)"
            ),
            UrlsNamed.writtenIn(
                "Clip https://en.wikipedia.org/wiki/Kotlin_(programming_language). " +
                    "And (see https://en.wikipedia.org/wiki/Dune_(novel))."
            )
        )
    }

    @Test
    fun `a clip of another address is the only one the request writes, and none of several`() {
        val requests = listOf("clip https://x.com/a", "clip https://x.com/a and https://x.com/b")

        val clipped = requests.map { request ->
            listOf("https://x.com/B/", "https://y.com").map { url ->
                UrlsNamed
                    .shaped(listOf(PlannedStep(ActionKind.CLIP_URL, mapOf(ActionField.URL to url))), request)
                    .single()[ActionField.URL]
            }
        }

        assertEquals(
            listOf(listOf<String?>("https://x.com/a", "https://x.com/a"), listOf<String?>("https://x.com/b", null)),
            clipped
        )
    }
}
