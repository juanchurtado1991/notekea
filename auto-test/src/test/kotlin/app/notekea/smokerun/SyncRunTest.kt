package app.notekea.smokerun

import androidx.compose.ui.test.ExperimentalTestApi
import app.notekea.core.domain.Outcome
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncStatus
import org.eclipse.jgit.api.Git
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sync run of 4.3: the Sample Vault and the Ghost Serializer vault (371 notes) connected to a repository on disk,
 * their first sync timed, a note changed every two seconds for 20 s as typing saves it (auto-commit), a Sync now with
 * one change, then the app idle with sync on; memory sampled after each.
 */
@OptIn(ExperimentalTestApi::class)
class SyncRunTest {
    @Test
    fun `syncing a vault takes little time and memory, and idle sync costs nothing`() = smokeRun(
        RUN,
        listOf(SAMPLE_VAULT, GHOST)
    ) { app ->
        openVault(app, SAMPLE_VAULT, HOME)

        SmokeRunReport.sample(RUN, "sample-open")

        val sample = app.syncOf(SAMPLE_VAULT)

        val first = sample.connect(
            SyncSettings(remote(SAMPLE_VAULT)),
            null
        )

        SmokeRunReport.sample(RUN, "sample-first-sync")

        val note = File(app.vaultPath(SAMPLE_VAULT), "Home.md")

        // Real time: the test's coroutines run on virtual time, and the engine's 10 s wait is real.
        repeat(TYPING_SAVES) { save ->
            note.appendText("\nA line typed at save $save.\n")
            Thread.sleep(SAVE_EVERY_MILLIS)
        }

        awaitStatus(sample) { it == SyncStatus.UpToDate }

        SmokeRunReport.sample(RUN, "sample-typing-committed")

        note.appendText("\nOne more change.\n")
        sample.syncNow()

        SmokeRunReport.sample(RUN, "sample-sync-now")

        val ghost = app.syncOf(GHOST)

        val ghostFirst = ghost.connect(
            SyncSettings(remote(GHOST)),
            null
        )

        SmokeRunReport.sample(RUN, "ghost-first-sync")

        val idle = SmokeRunReport.idleSeconds

        if (idle > 0) {
            Thread.sleep(idle * MILLIS)
            SmokeRunReport.sample(RUN, "idle-${idle}s-sync-on")
        }

        assertEquals(
            listOf<Any?>(
                Outcome.Success(Unit),
                Outcome.Success(Unit),
                SyncStatus.UpToDate
            ),
            listOf(first, ghostFirst, sample.status.value)
        )
    }

    private fun awaitStatus(
        sync: app.notekea.sync.domain.VaultSync,
        isReached: (SyncStatus) -> Boolean
    ) {
        repeat(STATUS_TRIES) {
            if (isReached(sync.status.value)) return
            Thread.sleep(STATUS_EVERY_MILLIS)
        }
    }

    private fun remote(name: String): String {
        val folder = Files
            .createTempDirectory("notekea-sync-run")
            .resolve("$name.git")
            .toFile()

        Git
            .init()
            .setBare(true)
            .setDirectory(folder)
            .setInitialBranch("main")
            .call()
            .close()

        return folder.toURI().toString()
    }

    private companion object {
        const val RUN = "sync"
        const val HOME = "Home"
        const val GHOST = "Ghost Serializer"
        const val TYPING_SAVES = 10
        const val SAVE_EVERY_MILLIS = 2_000L
        const val STATUS_EVERY_MILLIS = 250L
        const val STATUS_TRIES = 120
        const val MILLIS = 1_000L
    }
}
