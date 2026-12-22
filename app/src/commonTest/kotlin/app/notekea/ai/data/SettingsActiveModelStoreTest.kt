package app.notekea.ai.data

import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.domain.FakeAppDispatchers
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The model in use is kept between runs, and none is kept after its deletion. */
class SettingsActiveModelStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()

    private fun store() = SettingsActiveModelStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `no model is in use at first, and a chosen one is kept for the next run`() = runTest(
        testDispatcher
    ) {
        val firstRun = store().observe().first()
        store().save(ModelSize.STANDARD)

        assertEquals(
            listOf(null, ModelSize.STANDARD),
            listOf(firstRun, store().observe().first())
        )
    }

    @Test
    fun `clearing it, or a size this version does not know, keeps none`() = runTest(
        testDispatcher
    ) {
        store().save(ModelSize.LARGE)
        store().save(null)
        val cleared = store().observe().first()

        settings.putString("models.active", "huge")

        assertEquals(
            listOf(null, null),
            listOf(cleared, store().observe().first())
        )
    }
}
