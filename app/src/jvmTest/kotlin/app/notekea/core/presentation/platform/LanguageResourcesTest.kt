package app.notekea.core.presentation.platform

import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.resources.Res
import app.notekea.resources.chat_not_found
import app.notekea.resources.chat_problem_many
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A string read in a language of its own, whatever the app is in: a reply is in its question's. */
class LanguageResourcesTest {
    @AfterTest
    fun tearDown() {
        AppLocale.apply(AppLanguage.SYSTEM)
    }

    @Test
    fun `a string is in the language asked for, not the app's`() = runTest {
        val read = listOf(AppLanguage.SPANISH, AppLanguage.ENGLISH).map { language ->
            AppLocale.apply(language)
            listOf(stringIn("en", Res.string.chat_not_found), stringIn("es", Res.string.chat_not_found))
        }

        val both = listOf(ENGLISH, SPANISH)
        assertEquals(listOf(both, both), read)
    }

    @Test
    fun `a language with no strings yet is shown in English, even in a Spanish app`() = runTest {
        AppLocale.apply(AppLanguage.SPANISH)
        assertEquals(ENGLISH, stringIn("fr", Res.string.chat_not_found))
    }

    @Test
    fun `reading another language leaves the app's as it was`() = runTest {
        AppLocale.apply(AppLanguage.SPANISH)
        stringIn("de", Res.string.chat_not_found)

        assertEquals(
            Locale.forLanguageTag("es") to SPANISH,
            Locale.getDefault() to getString(Res.string.chat_not_found)
        )
    }

    // The Spanish line had the limit written in it, so a new limit would have left it wrong.
    @Test
    fun `the arguments of a string are written in every language`() = runTest {
        val lines = listOf("en", "es").map { stringIn(it, Res.string.chat_problem_many, 80, 35) }
        assertEquals(listOf(true, true), lines.map { "80" in it && "35" in it })
    }

    private companion object {
        const val ENGLISH = "I couldn't find this in your notes."
        const val SPANISH = "No encontré esto en tus notas."
    }
}
