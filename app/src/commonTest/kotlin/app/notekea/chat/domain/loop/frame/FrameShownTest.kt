package app.notekea.chat.domain.loop.frame

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note the chat is talking about is marked to the frame's model; with none marked, the notes read as before. */
class FrameShownTest {
    private fun candidate(path: String, isTalkedAbout: Boolean = false) = FrameCandidates.Candidate(
        path = RelativePath(value = path),
        gist = "",
        entries = emptyList(),
        isTalkedAbout = isTalkedAbout
    )

    @Test
    fun `the note the last answer wrote is marked, and what the mark means is said once`() {
        val shown = FrameShown(
            notes = listOf(
                candidate(path = "Books/Reading list.md"),
                candidate(path = "Books/Deep Work.md", isTalkedAbout = true)
            ),
            extra = emptyList()
        )

        assertEquals(
            expected = "Notes:\nN1 Books/Reading list.md\nN2 Books/Deep Work.md (talked about)\n" +
                "A note marked (talked about) is open, or the chat's last answer wrote, changed or cited it: a " +
                "request that says this note or that note, with no name, means it.",
            actual = shown.text
        )
    }

    @Test
    fun `with no note marked, nothing is said of marks`() {
        val shown = FrameShown(notes = listOf(candidate("Books/Deep Work.md")), extra = emptyList())
        assertEquals(expected = "Notes:\nN1 Books/Deep Work.md", actual = shown.text)
    }
}
