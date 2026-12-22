package app.notekea.chat.presentation

import app.notekea.chat.domain.turn.TaskChoice
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ClipAsked
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.chat.presentation.viewmodel.SectionRequest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The four ways to clip a page's links, as the requests the chat acts on. */
class SectionRequestTest {
    private val section = SectionAsked(URL, URL, 23, 0)

    private fun requestOf(
        asked: SectionAsked,
        isWhole: Boolean,
        depth: Int
    ): TurnTask = SectionRequest.of(
        asked,
        isWhole,
        false,
        depth
    )

    @Test
    fun `a deep choice and the whole documentation are counted first, and clipped once confirmed`() {
        val counted = section.copy(depth = ClipAsked.FULL_DEPTH, isCounted = true)

        val requests = listOf(
            requestOf(section, false, 1),
            requestOf(section, true, 1),
            requestOf(section, true, 2),
            requestOf(section, true, ClipAsked.FULL_DEPTH),
            requestOf(counted, true, ClipAsked.FULL_DEPTH)
        )

        assertEquals(
            listOf(
                "clip only $URL",
                "clip $URL with its linked pages",
                "clip $URL with its linked pages, 2 levels deep, count first",
                "clip $URL with its linked pages, the whole documentation, count first",
                "clip $URL with its linked pages, the whole documentation"
            ),
            requests.map { it.text }
        )
    }

    @Test
    fun `the request holds what was chosen`() {
        val every = SectionRequest.of(section, true, true, 1)

        val chosen = listOf(
            requestOf(section, false, 2),
            requestOf(section, true, 1),
            every,
            requestOf(section, true, 2)
        ).map { it.choice }

        assertEquals(
            listOf(
                ClipAsked(true),
                ClipAsked(isSection = true),
                ClipAsked(isSection = true, isEvery = true),
                ClipAsked(isSection = true, depth = 2, isCounted = true)
            ).map { TaskChoice.Clip(it) },
            chosen
        )
    }

    private companion object {
        const val URL = "https://x.com/docs/"
    }
}
