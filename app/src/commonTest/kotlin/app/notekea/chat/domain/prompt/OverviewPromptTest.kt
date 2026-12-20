package app.notekea.chat.domain.prompt

import app.notekea.core.notes.domain.NoteFixtures
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The vault's map the model reads for an overview: each note's first words, its marks left out. */
class OverviewPromptTest {
    // The seventh review of 2026-12-20: an autolink was dropped with the HTML tags, so the model never saw it.
    @Test
    fun `a note's first words keep an autolink's address and drop HTML tags and comments`() {
        val path = "Links/Sites.md"

        val map = OverviewPrompt.mapOf(
            notes = listOf(NoteFixtures.entry(path = path)),
            texts = mapOf(RelativePath(value = path) to "See <https://x.com> and <b>bold</b> %%hidden%% here")
        )

        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf("See https://x.com and bold here" in map, "hidden" in map, "<b>" in map)
        )
    }
}
