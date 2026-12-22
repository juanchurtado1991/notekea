package app.notekea.tree.domain

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import kotlin.test.Test
import kotlin.test.assertEquals

class TagRankingTest {
    @Test
    fun `the most used tags come first, ties in alphabetical order ignoring case`() {
        val notes = listOf(
            entry(
                "Arepas.md",
                metadata = tags("recipe", "venezuelan")
            ),
            entry(
                "Pasta.md",
                metadata = tags("recipe", "Italian")
            ),
            entry("Lisbon.md", metadata = tags("travel")),
            entry("Welcome.md")
        )

        assertEquals(
            listOf("recipe", "Italian", "travel", "venezuelan"),
            TagRanking().byUse(notes)
        )
    }
}
