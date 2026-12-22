package app.notekea.autotest

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.data.PropertiesFileSettingsFactory
import app.notekea.core.preferences.data.SettingsAppPreferencesStore
import app.notekea.core.preferences.domain.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notekea QA speaks Spanish the first time, as its manual cases do, and then keeps the tester's choice. */
class QaLanguageTest {
    private val folder = Files.createTempDirectory("qa-language")

    @Test
    fun `the first start is in Spanish, and a language the tester picks afterwards stays`() {
        QaLanguage.startInSpanishOnce(folder)
        val first = languageIn(folder)

        runBlocking {
            val store = storeIn(folder)

            store.save(
                store.observe().first().copy(AppLanguage.ENGLISH)
            )
        }

        QaLanguage.startInSpanishOnce(folder)

        assertEquals(
            listOf(AppLanguage.SPANISH, AppLanguage.ENGLISH),
            listOf(first, languageIn(folder))
        )
    }

    private fun languageIn(folder: Path): AppLanguage = runBlocking {
        storeIn(folder).observe().first().language
    }

    private fun storeIn(folder: Path) = SettingsAppPreferencesStore(
        PropertiesFileSettingsFactory(folder.toString()).create(),
        JvmAppDispatchers()
    )
}
