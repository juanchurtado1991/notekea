package app.notekea.settings.presentation.appearance

import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.FakeAppearanceStore
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.presentation.ViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Settings → Appearance: it shows the kept appearance and keeps each choice. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceViewModelTest : ViewModelTestBase() {
    @Test
    fun `a choice that cannot be kept says so, until the next one is`() = runTest(
        testDispatcher
    ) {
        val store = FakeAppearanceStore().apply { failure = IllegalStateException("bug") }

        val viewModel = AppearanceViewModel(store)
        advanceUntilIdle()

        viewModel.onIntent(AppearanceIntent.OnThemeChoose(ColorTheme.FOREST))
        advanceUntilIdle()
        val failed = viewModel.state.value.hasSaveFailed
        store.failure = null
        viewModel.onIntent(AppearanceIntent.OnThemeChoose(ColorTheme.FOREST))
        advanceUntilIdle()

        assertEquals(
            true to false,
            failed to viewModel.state.value.hasSaveFailed
        )
    }

    @Test
    fun `reduce motion is kept with the theme, and off again on a second click`() = runTest(
        testDispatcher
    ) {
        val store = FakeAppearanceStore(Appearance(ColorTheme.FOREST))
        val viewModel = AppearanceViewModel(store)
        advanceUntilIdle()

        viewModel.onIntent(AppearanceIntent.OnReduceMotionToggle)
        advanceUntilIdle()
        val turnedOn = store.kept
        viewModel.onIntent(AppearanceIntent.OnReduceMotionToggle)
        advanceUntilIdle()

        assertEquals(
            listOf(
                Appearance(ColorTheme.FOREST, reduceMotion = true),
                Appearance(ColorTheme.FOREST)
            ),
            listOf(turnedOn, store.kept)
        )
    }

    @Test
    fun `use the system's accent is kept as it is turned on and off`() = runTest(testDispatcher) {
        val store = FakeAppearanceStore()
        val viewModel = AppearanceViewModel(store)
        advanceUntilIdle()

        viewModel.onIntent(AppearanceIntent.OnSystemAccentToggle)
        advanceUntilIdle()
        val turnedOn = store.kept
        viewModel.onIntent(AppearanceIntent.OnSystemAccentToggle)
        advanceUntilIdle()

        assertEquals(
            listOf(
                Appearance(usesSystemAccent = true),
                Appearance()
            ),
            listOf(turnedOn, store.kept)
        )
    }

    @Test
    fun `it shows the kept appearance, and a theme and a mode chosen are kept together`() = runTest(
        testDispatcher
    ) {
        val store = FakeAppearanceStore(Appearance(ColorTheme.FOREST))
        val viewModel = AppearanceViewModel(store)
        advanceUntilIdle()
        val shown = viewModel.state.value.appearance

        viewModel.onIntent(AppearanceIntent.OnModeChoose(ThemeMode.DARK))
        viewModel.onIntent(AppearanceIntent.OnThemeChoose(ColorTheme.CANVAS))
        advanceUntilIdle()

        val chosen = Appearance(ColorTheme.CANVAS, ThemeMode.DARK)

        assertEquals(
            listOf(Appearance(ColorTheme.FOREST), chosen, chosen),
            listOf(shown, viewModel.state.value.appearance, store.kept)
        )
    }
}
