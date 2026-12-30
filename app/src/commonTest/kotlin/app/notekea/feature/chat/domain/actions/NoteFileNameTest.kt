package app.notekea.feature.chat.domain.actions

import app.notekea.feature.clips.domain.clip.WebClipNote
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteFileNameTest {
    @Test
    fun `a title loses what a file system forbids and what breaks a wiki link`() {
        val title = "C# [draft] a/b\\c:d*e?f\"g<h>i|j^k"

        assertEquals(
            listOf("C draft abcdefghijk", "C draft a b c d e f g h i j k"),
            listOf(NoteFileName.of(title), WebClipNote.nameOf(title))
        )
    }

    @Test
    fun `a title's dots and spaces at its ends are left out, also where it is cut`() {
        val cut = "a".repeat(79) + " long title"

        assertEquals(
            listOf("NET (and .NET Core)", "Acme Inc", "a".repeat(79), "Web page"),
            listOf(".NET (and .NET Core)", "Acme Inc. ", cut, "...").map { WebClipNote.nameOf(it) }
        )

        assertEquals(
            listOf("NET", "Acme Inc", "Untitled"),
            listOf(".NET", "Acme Inc.", "...").map { NoteFileName.of(it) }
        )
    }
}
