package app.notekea.chat.domain.replies

import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 14 and fresh 22, batch 20p: asked how the folders could be laid out, the 12B moved Reading list "to
 * Books", where it is, and said lines twice. The code leaves those lines out, the folder told after a colon and the
 * reason after it too ("Reading list: Move to Books (with the others)", 2026-12-15).
 */
class LayoutLinesTest {
    private val notes = listOf(
        entry(path = "Books/Reading list.md"),
        entry(path = "Templates/Daily.md"),
        entry(path = "Projects/Notekea launch.md"),
        entry(path = "Home.md"),
        entry(path = "Journal/Daily/2026-10-21.md"),
        entry(path = "Journal/Daily/2026-10-20.md"),
        entry(path = "Meetings/Offsite (2026).md"),
        entry(path = "Meetings/2026-10-21 Kickoff.md"),
        entry(path = "Guides/Properties.md"),
        entry(path = "Meetings/Vendor call.md"),
        entry(path = "Templates/Meeting.md")
    )

    @Test
    fun `a note sent to the folder it is in, and a line said again, are left out`() {
        val answer = listOf(
            "* Keep: Books",
            "* Move: Reading list to the Books folder.",
            "* Move: Notekea launch to a new Work folder",
            "* Move: Home to a Dashboard folder",
            "* Move: Notekea launch to a new Work folder",
            "*   **Reading list:** Move to **Books** (This belongs with the other books).",
            "* Vendor call: move to Meetings",
            "* **Notekea launch**: Move to **Projects** (It is there, but group it with Reading list)",
            "* Move: 2026-10-21 Kickoff to Meetings",
            "* Move: Property notes to the Guides folder.",
            "* Move: Vendor call to the Meetings folder.",
            "* Move: Daily to Templates",
            "* Move: Meeting to Templates",
            "* Merge Journal/Daily into Templates",
            "* Merge Meetings into Templates",
            "* Move: Reading list and Notekea launch to Books",
            "* **Reading list:** move from Books to Personal",
            "* Reading list: de Books a Personal",
            "* Vendor call: Meetings/Vendors",
            "* Vendor call: Archive/Meetings",
            "* Move Meetings/Offsite (2026) to Archive",
            "* Move: 2026-10-20 to Journal/Daily",
            "* New Dashboard folder: Home"
        ).joinToString(separator = "\n")

        assertEquals(
            expected = listOf(
                "* Keep: Books",
                "* Move: Notekea launch to a new Work folder",
                "* Move: Home to a Dashboard folder",
                "* Merge Journal/Daily into Templates",
                "* Merge Meetings into Templates",
                "* Move: Reading list and Notekea launch to Books",
                "* **Reading list:** move from Books to Personal",
                "* Reading list: de Books a Personal",
                "* Vendor call: Meetings/Vendors",
                "* Vendor call: Archive/Meetings",
                "* Move Meetings/Offsite (2026) to Archive",
                "* New Dashboard folder: Home"
            ).joinToString(separator = "\n"),
            actual = LayoutLines(notes = notes).kept(text = answer)
        )
    }
}
