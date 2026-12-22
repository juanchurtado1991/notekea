package app.notekea.settings.presentation.preferences

import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.core.preferences.domain.AppPreferences
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.preferences.domain.LineWidth
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings → General and Editor: each change is saved at once. */
@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesViewModelTest : ViewModelTestBase() {
    @Test
    fun `the language, the last vault, the welcome, the text size and the line width are saved as chosen`() =
        runTest(testDispatcher) {
            val store = FakeAppPreferencesStore(AppPreferences(hasSeenWelcome = true))
            val viewModel = PreferencesViewModel(store)
            advanceUntilIdle()

            listOf(
                PreferencesIntent.OnLanguageChoose(AppLanguage.SPANISH),
                PreferencesIntent.OnOpenLastVaultToggle,
                PreferencesIntent.OnShowWelcomeAgain,
                PreferencesIntent.OnTextSizeChoose(18),
                PreferencesIntent.OnLineWidthChoose(LineWidth.READABLE)
            ).forEach {
                viewModel.onIntent(it)
                advanceUntilIdle()
            }

            assertEquals(
                AppPreferences(
                    AppLanguage.SPANISH,
                    false,
                    18,
                    LineWidth.READABLE,
                    false
                ),
                store.saved
            )
        }

    @Test
    fun `a choice made before the preferences are read keeps the others as saved`() = runTest(testDispatcher) {
        val saved = AppPreferences(AppLanguage.SPANISH, textSize = 18, hasSeenWelcome = true)
        val store = FakeAppPreferencesStore(saved)

        PreferencesViewModel(store).onIntent(PreferencesIntent.OnLineWidthChoose(LineWidth.READABLE))
        advanceUntilIdle()

        assertEquals(saved.copy(lineWidth = LineWidth.READABLE), store.saved)
    }
}
