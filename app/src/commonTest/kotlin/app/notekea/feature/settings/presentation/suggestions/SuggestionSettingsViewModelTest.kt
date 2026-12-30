package app.notekea.feature.settings.presentation.suggestions

import app.notekea.core.suggestions.domain.FakeSuggestionPreferencesStore
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.core.ui.mvi.ViewModelTestBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SuggestionSettingsViewModelTest : ViewModelTestBase() {
    private val store = FakeSuggestionPreferencesStore(
        SuggestionPreferences(learnt = setOf("LINK_NOTES"), tip = "TAGS")
    )

    @Test
    fun `a kind and the tips turned off are kept, and the tips shown again forget what was learnt`() =
        runTest(testDispatcher) {
            val viewModel = SuggestionSettingsViewModel(store)
            advanceUntilIdle()
            val toggle = SuggestionSettingsIntent.OnKindToggle(SuggestionKind.DUPLICATES)
            viewModel.onIntent(toggle)
            advanceUntilIdle()
            viewModel.onIntent(SuggestionSettingsIntent.OnTipsToggle)
            advanceUntilIdle()
            viewModel.onIntent(SuggestionSettingsIntent.OnTipsAgain)
            advanceUntilIdle()
            val saved = store.saved.value

            assertEquals(
                listOf<Any?>(false, false, emptySet<String>(), null),
                listOf(
                    SuggestionKind.DUPLICATES in saved.kinds,
                    saved.showsTips,
                    saved.learnt,
                    saved.tip
                )
            )
        }
}
