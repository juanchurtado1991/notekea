package app.notekea.vault.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.vault.domain.RecentVault
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SettingsRecentVaultsStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsRecentVaultsStore(
        settings,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `recent vaults round-trip in order`() = runTest(testDispatcher) {
        val recentVaults = listOf(
            recent(NOTES, LATER),
            recent(WORK, EARLIER)
        )

        store.write(recentVaults)

        assertEquals(
            recentVaults,
            store.read()
        )
    }

    @Test
    fun `a shorter list removes the entries it no longer has`() = runTest(
        testDispatcher
    ) {
        store.write(
            listOf(
                recent(NOTES, LATER),
                recent(WORK, EARLIER)
            )
        )

        store.write(
            listOf(
                recent(WORK, LATER)
            )
        )

        assertEquals(
            setOf(
                "vaults.recent.count",
                "vaults.recent.0.path",
                "vaults.recent.0.openedAt"
            ),
            settings.keys
        )
    }

    @Test
    fun `an entry without a path is dropped and one without a time is kept as long ago`() = runTest(
        testDispatcher
    ) {
        settings.putInt("vaults.recent.count", 2)

        settings.putLong("vaults.recent.0.openedAt", LATER)

        settings.putString("vaults.recent.1.path", WORK)

        assertEquals(
            listOf(
                recent(WORK, 0L)
            ),
            store.read()
        )
    }

    private fun recent(path: String, millis: Long): RecentVault = RecentVault(
        path,
        Instant.fromEpochMilliseconds(millis)
    )

    companion object {
        private const val EARLIER = 1_700_000_000_000L
        private const val LATER = 1_800_000_000_000L
        private const val NOTES = "/home/ana/Notes"
        private const val WORK = "/home/ana/Work"
    }
}
