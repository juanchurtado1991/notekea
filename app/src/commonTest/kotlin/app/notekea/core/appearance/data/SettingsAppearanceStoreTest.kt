package app.notekea.core.appearance.data

import app.notekea.core.appearance.domain.Appearance
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.appearance.domain.ThemeMode
import app.notekea.core.domain.FakeAppDispatchers
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsAppearanceStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()

    private fun store() = SettingsAppearanceStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `the app starts in Sky following the system, and a choice is kept for the next run`() =
        runTest(testDispatcher) {
            val firstRun = store().observe().first()

            assertEquals(ColorTheme.SKY, firstRun.theme)

            store().save(
                Appearance(ColorTheme.FOREST, ThemeMode.DARK)
            )

            assertEquals(
                listOf(
                    Appearance(),
                    Appearance(ColorTheme.FOREST, ThemeMode.DARK)
                ),
                listOf(firstRun, store().observe().first())
            )
        }

    @Test
    fun `reduce motion starts off and a choice is kept for the next run`() = runTest(
        testDispatcher
    ) {
        val firstRun = store().observe().first()
        store().save(Appearance(reduceMotion = true))

        assertEquals(
            listOf(false, true),
            listOf(
                firstRun.reduceMotion,
                store().observe().first().reduceMotion
            )
        )
    }

    @Test
    fun `whoever kept a theme that is gone gets Sky, and Workspace Blue's id is Harbor`() = runTest(
        testDispatcher
    ) {
        val kept = (GONE_THEMES + "workspace_blue").map {
            settings.putString("app.theme", it)
            store().observe().first().theme
        }

        assertEquals(
            List(size = GONE_THEMES.size) { ColorTheme.SKY } + ColorTheme.HARBOR,
            kept
        )
    }

    @Test
    fun `a window following the appearance sees each choice at once`() = runTest(
        testDispatcher
    ) {
        val store = store()
        val seen = mutableListOf<Appearance>()

        val following = launch {
            store
                .observe()
                .take(count = 2)
                .toList(seen)
        }

        advanceUntilIdle()

        store.save(Appearance(ColorTheme.PAPER))
        advanceUntilIdle()
        following.join()

        assertEquals(
            listOf(Appearance(), Appearance(ColorTheme.PAPER)),
            seen
        )
    }

    // The code review of 2026-11-22: a second save ran inside the first, which then put its own
    // appearance over it in the windows while the file kept the second.
    @Test
    fun `two saves at once end with the file and the windows on the one asked last`() = runTest(
        testDispatcher
    ) {
        val store = store()
        val elsewhere = HeldDispatcher()

        // The first save comes from a dispatcher of its own, held between its steps.
        launch(elsewhere) {
            store.save(Appearance(ColorTheme.FOREST))
        }

        elsewhere.runHeld()

        launch { store.save(Appearance(ColorTheme.PAPER)) }

        advanceUntilIdle()
        elsewhere.runHeld()
        advanceUntilIdle()

        assertEquals(
            listOf(ColorTheme.PAPER, ColorTheme.PAPER),
            listOf(store, store()).map { it.observe().first().theme }
        )
    }

    // Runs what it is given only when told, so a test decides when a coroutine on it goes on.
    private class HeldDispatcher : CoroutineDispatcher() {
        private val held = mutableListOf<Runnable>()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            held += block
        }

        fun runHeld() {
            while (held.isNotEmpty()) held.removeAt(0).run()
        }
    }

    @Test
    fun `a theme or mode this version does not know falls back to the default`() = runTest(
        testDispatcher
    ) {
        settings.putString("app.theme", "a_later_theme")

        settings.putString("app.theme_mode", "dusk")

        assertEquals(
            Appearance(),
            store().observe().first()
        )
    }

    private companion object {
        val GONE_THEMES = listOf("polar", "desert", "storm", "ocean", "lavender", "lagoon", "default")
    }
}
