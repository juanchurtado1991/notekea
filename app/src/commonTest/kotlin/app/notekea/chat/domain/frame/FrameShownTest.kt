package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** A note the chat is talking about is marked to the frame's model; with none marked, nothing is. */
class FrameShownTest {
    @Test
    fun `the note the last answer wrote is marked, and what the mark means is said once`() {
        val shown = FrameShown(
            listOf(
                candidate("Books/Reading list.md"),
                candidate("Books/Deep Work.md", isTalkedAbout = true)
            ),
            emptyList()
        )

        assertEquals(
            "Notes:\nN1 Books/Reading list.md\nN2 Books/Deep Work.md (talked about)\n" +
                "A note marked (talked about) is open, or the chat's last answer wrote, changed or cited it: a " +
                "request that says this note or that note, with no name, means it.",
            shown.text
        )
    }

    @Test
    fun `with no note marked, nothing is said of marks`() {
        val shown = FrameShown(listOf(candidate("Books/Deep Work.md")), emptyList())
        assertEquals("Notes:\nN1 Books/Deep Work.md", shown.text)
    }
}
