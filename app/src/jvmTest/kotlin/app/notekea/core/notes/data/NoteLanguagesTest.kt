package app.notekea.core.notes.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** The language a note is read in, told by its words, or by the vault when they do not tell. */
class NoteLanguagesTest {
    private val languages = NoteLanguages("en")

    // The review of the word lists: a tie took the first of the list, so a short Spanish note was read as Catalan.
    @Test
    fun `a note too short to tell is in a language the vault uses, and in the computer's in an empty vault`() {
        val found = listOf(listOf("en", "es"), listOf("en"), emptyList())
            .map { usual -> languages.of("Masa de maíz") { usual }.code }

        assertEquals(listOf("es", "en", "en"), found)
    }

    @Test
    fun `a note that tells its language is read in it, whatever the vault's`() {
        val found = listOf("Die Häuser der Stadt und ihre Gärten", "Les maisons de la ville et leurs jardins sont là")
            .map { text -> languages.of(text) { listOf("es") }.code }

        assertEquals(listOf("de", "fr"), found)
    }

    @Test
    fun `in a language Lucene does not know the words are kept whole`() {
        val language = NoteLanguages("ja").of("寿司") { emptyList() }

        assertEquals("plain" to listOf("sushi"), language.code to language.termsOf("Sushi"))
    }
}
