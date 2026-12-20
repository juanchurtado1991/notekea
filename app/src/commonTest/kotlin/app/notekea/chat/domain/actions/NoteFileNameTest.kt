package app.notekea.chat.domain.actions

import app.notekea.clips.domain.WebClipNote
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note's or a clip's name from a title leaves out what no system and no wiki link takes. */
class NoteFileNameTest {
    // The ninth review of 2026-12-20: the two names kept their own copy of these characters; core's rules give them.
    @Test
    fun `a title loses what a file system forbids and what breaks a wiki link`() {
        val title = "C# [draft] a/b\\c:d*e?f\"g<h>i|j^k"

        assertEquals(
            expected = listOf("C draft abcdefghijk", "C draft a b c d e f g h i j k"),
            actual = listOf(NoteFileName.of(title = title), WebClipNote.nameOf(title = title))
        )
    }
}
