package app.notekea.feature.chat.domain.prompt

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures
import kotlin.test.Test
import kotlin.test.assertEquals

class OverviewPromptTest {
    @Test
    fun `a note's first words keep an autolink's address and drop HTML tags and comments`() {
        val path = "Links/Sites.md"

        val map = OverviewPrompt.mapOf(
            listOf(NoteFixtures.entry(path)),
            mapOf(RelativePath(value = path) to "See <https://x.com> and <b>bold</b> %%hidden%% here")
        )

        assertEquals(
            listOf(true, false, false),
            listOf("See https://x.com and bold here" in map, "hidden" in map, "<b>" in map)
        )
    }
}
