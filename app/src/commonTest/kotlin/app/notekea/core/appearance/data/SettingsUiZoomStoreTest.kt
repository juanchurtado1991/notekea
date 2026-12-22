package app.notekea.core.appearance.data

import app.notekea.core.domain.FakeAppDispatchers
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsUiZoomStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()

    private fun store() = SettingsUiZoomStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `the app starts at its own size, and a zoom is kept for the next run within its limits`() =
        runTest(testDispatcher) {
            val firstRun = store().scale()
            store().setScale(1.3f)
            val nextRun = store().scale()
            store().setScale(5f)

            assertEquals(
                listOf(1f, 1.3f, 1.6f),
                listOf(firstRun, nextRun, store().scale())
            )
        }
}
