package app.notekea.core.notes.data

import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.presentation.platform.AppLocale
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

    // The review of the word lists: of English Lucene counted 33 words, without "I", "have" or "her", and of Danish 94.
    @Test
    fun `a short English note is English's, whatever its neighbours have in common with it`() {
        val found = listOf("I have her recipes", "What did you do", "Jeg har ikke set hende")
            .map { text -> languages.of(text) { listOf("en") }.code }

        assertEquals(listOf("en", "en", "da"), found)
    }

    // The app takes its own language before the notes are read, and the vault was then thought to be in it.
    @Test
    fun `the computer's language is the one it started with, not the app's`() {
        val computer = NoteLanguages().of("寿司") { emptyList() }.code

        val inEach = try {
            listOf(AppLanguage.ENGLISH, AppLanguage.SPANISH).map { language ->
                AppLocale.apply(language)
                NoteLanguages().of("寿司") { emptyList() }.code
            }
        } finally {
            AppLocale.apply(AppLanguage.SYSTEM)
        }

        assertEquals(listOf(computer, computer), inEach)
    }

    @Test
    fun `in a language Lucene does not know the words are kept whole`() {
        val language = NoteLanguages("ja").of("寿司") { emptyList() }

        assertEquals("plain" to listOf("sushi"), language.code to language.termsOf("Sushi"))
    }
}
