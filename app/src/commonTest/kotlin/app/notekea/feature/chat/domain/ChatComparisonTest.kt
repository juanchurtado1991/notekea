package app.notekea.feature.chat.domain

import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.feature.chat.domain.answer.PropertyPassages
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.domain.prompt.OverviewPrompt
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatComparisonTest {
    @Test
    fun `books asked in Spanish give the books' properties to answer from`() {
        val dune = app.notekea.core.notes.domain.files.NoteFixtures.entry(
            "Books/Dune.md",
            metadata = app.notekea.core.notes.domain.NoteMetadata.NONE.copy(
                properties = listOf(NoteProperty("finished", PropertyValue.Checkbox(true)))
            )
        )

        assertEquals(
            listOf("Dune — finished: true"),
            PropertyPassages
                .of(
                    question = "cuantos libros terminé?",
                    notes = listOf(dune),
                    found = setOf(dune.file.path)
                ).map { it.text }
        )
    }

    @Test
    fun `the vault's overview names the notes marked with a priority`() {
        val launch = app.notekea.core.notes.domain.files.NoteFixtures.entry(
            "Projects/Notekea launch.md",
            metadata = app.notekea.core.notes.domain.NoteMetadata.NONE.copy(
                properties = listOf(NoteProperty("priority", PropertyValue.Number("1")))
            )
        )

        assertEquals(true, MARKED in OverviewPrompt.mapOf(listOf(launch)))
    }

    @Test
    fun `a folder of daily notes is mapped by its first and last date`() {
        val days = listOf("2026-10-22", "2026-10-20", "2026-10-25").map {
            app.notekea.core.notes.domain.files.NoteFixtures
                .entry("Journal/Daily/$it.md")
        }

        assertEquals(
            true,
            "- Journal/Daily (3): dated 2026-10-20 to 2026-10-25" in
                OverviewPrompt.mapOf(days)
        )
    }

    @Test
    fun `the map holds and counts only the notes, never the files that are no notes`() {
        val paths = listOf("Recipes/Arepas.md", "Recipes/Pancakes.md", "Assets/Weekly menu.pdf")
        val files = paths.map {
            app.notekea.core.notes.domain.files.NoteFixtures
                .entry(it)
        }

        val map = OverviewPrompt.mapOf(files)

        assertEquals(listOf("2 notes.", false), listOf(map.lines().first(), "Weekly menu" in map))
    }

    @Test
    fun `how many books asked in Spanish is answered in Spanish`() {
        assertEquals("Spanish", SpokenLanguage.of("cuántos libros terminé?"))
    }

    private companion object {
        const val MARKED = "Marked: Notekea launch (priority: 1)"
    }
}
