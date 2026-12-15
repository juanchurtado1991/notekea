package app.notekea.chat.domain

import app.notekea.chat.domain.answer.PropertyPassages
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.prompt.OverviewPrompt
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The chat's answers compared with Claude's own, read from the same Sample Vault (2026-11-11), each difference as the
 * rule that fixes it: the books' properties, the notes marked with a priority and the language of the answer.
 */
class ChatComparisonTest {
    @Test
    fun `books asked in Spanish give the books' properties to answer from`() {
        val dune = app.notekea.core.notes.domain.NoteFixtures.entry(
            path = "Books/Dune.md",
            metadata = app.notekea.core.notes.domain.NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "finished",
                        value = PropertyValue.Checkbox(isChecked = true)
                    )
                )
            )
        )

        // The index's passages found Dune for the question, whatever language it asks in.
        assertEquals(
            expected = listOf("Dune — finished: true"),
            actual = PropertyPassages
                .of(
                    question = "cuantos libros terminé?",
                    notes = listOf(dune),
                    found = setOf(dune.file.path)
                )
                .map { it.text }
        )
    }

    @Test
    fun `the vault's overview names the notes marked with a priority`() {
        val launch = app.notekea.core.notes.domain.NoteFixtures.entry(
            path = "Projects/Notekea launch.md",
            metadata = app.notekea.core.notes.domain.NoteMetadata.NONE.copy(
                properties = listOf(
                    NoteProperty(
                        key = "priority",
                        value = PropertyValue.Number(text = "1")
                    )
                )
            )
        )

        assertEquals(
            expected = true,
            actual = MARKED in OverviewPrompt.mapOf(notes = listOf(launch))
        )
    }

    // Held-out 12 (2026-12-11): the journal said as "October 2026", not from its first day to its last.
    @Test
    fun `a folder of daily notes is mapped by its first and last date`() {
        val days = listOf("2026-10-22", "2026-10-20", "2026-10-25").map {
            app.notekea.core.notes.domain.NoteFixtures.entry(path = "Journal/Daily/$it.md")
        }

        assertEquals(
            expected = true,
            actual = "- Journal/Daily (3): dated 2026-10-20 to 2026-10-25" in
                OverviewPrompt.mapOf(notes = days)
        )
    }

    // Held-out 12 and fresh 19, batch 20e: the vault's PDF was counted as a note, and 40 notes were told as 41;
    // counted apart, as "1 file" beside three (batch 20h), as not every file is indexed. Only notes are mapped.
    @Test
    fun `the map holds and counts only the notes, never the files that are no notes`() {
        val paths = listOf("Recipes/Arepas.md", "Recipes/Pancakes.md", "Assets/Weekly menu.pdf")
        val files = paths.map { app.notekea.core.notes.domain.NoteFixtures.entry(path = it) }

        val map = OverviewPrompt.mapOf(notes = files)

        assertEquals(
            expected = listOf("2 notes.", false),
            actual = listOf(map.lines().first(), "Weekly menu" in map)
        )
    }

    @Test
    fun `how many books asked in Spanish is answered in Spanish`() {
        assertEquals(
            expected = "Spanish",
            actual = SpokenLanguage.of(text = "cuántos libros terminé?")
        )
    }

    private companion object {
        const val MARKED = "Marked: Notekea launch (priority: 1)"
    }
}
