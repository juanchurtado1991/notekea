package app.notekea.settings.presentation.suggestions

import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.suggestions.domain.FakeSuggestionPreferencesStore
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.core.suggestions.domain.SuggestionPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings → Suggestions: a kind off, the tips hidden, and the tips shown again from the first. */
@OptIn(ExperimentalCoroutinesApi::class)
class SuggestionSettingsViewModelTest : ViewModelTestBase() {
    private val store = FakeSuggestionPreferencesStore(
        initial = SuggestionPreferences(learnt = setOf("LINK_NOTES"), tip = "TAGS")
    )

    @Test
    fun `a kind and the tips turned off are kept, and the tips shown again forget what was learnt`() =
        runTest(testDispatcher) {
            val viewModel = SuggestionSettingsViewModel(store = store)
            advanceUntilIdle()
            val toggle = SuggestionSettingsIntent.OnKindToggle(kind = SuggestionKind.DUPLICATES)
            viewModel.onIntent(intent = toggle)
            advanceUntilIdle()
            viewModel.onIntent(intent = SuggestionSettingsIntent.OnTipsToggle)
            advanceUntilIdle()
            viewModel.onIntent(intent = SuggestionSettingsIntent.OnTipsAgain)
            advanceUntilIdle()
            val saved = store.saved.value

            assertEquals(
                expected = listOf<Any?>(false, false, emptySet<String>(), null),
                actual = listOf(
                    SuggestionKind.DUPLICATES in saved.kinds,
                    saved.showsTips,
                    saved.learnt,
                    saved.tip
                )
            )
        }
}
