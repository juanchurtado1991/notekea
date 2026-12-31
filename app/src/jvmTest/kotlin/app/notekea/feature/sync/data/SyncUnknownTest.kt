package app.notekea.feature.sync.data

import app.notekea.feature.sync.domain.FakeSyncSettingsStore
import app.notekea.feature.sync.domain.FakeTokenStore
import app.notekea.feature.sync.domain.SyncSettings
import app.notekea.feature.sync.domain.SyncStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** What a vault that syncs by hand says when it opens, with a note still to be committed. */
class SyncUnknownTest : TwoComputers("notekea-unknown") {
    private fun openedWith(change: () -> Unit): SyncStatus = runBlocking {
        laptop.write("Plan.md", "first\n")
        git.connect(laptop.path, url, null)
        laptop.write("Plan.md", "second\n")
        change()

        val settings = FakeSyncSettingsStore().apply {
            settings[laptop.path] = SyncSettings(url, isAuto = false)
        }

        val engine = SyncEngine(laptop.path, git, FakeTokenStore(), settings, { emptyFlow() }, this, 1.milliseconds)
        engine.start()
        engine.status.first { it != SyncStatus.NotConfigured && it != SyncStatus.Syncing }.also { engine.stop() }
    }

    @Test
    fun `a vault whose repository cannot be read is not up to date`() {
        val status = openedWith { laptop.write(".git/index", "damaged") }

        assertEquals(true, status is SyncStatus.Unknown)
    }

    @Test
    fun `the lock of the person's own Git does not keep what is pending from being known`() {
        val status = openedWith { laptop.write(".git/index.lock", "") }

        assertEquals(SyncStatus.Pending(1), status)
    }
}
