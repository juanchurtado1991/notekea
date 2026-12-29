package app.notekea.tree.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.VaultChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteIfExists
import kotlin.io.path.deleteRecursively
import kotlin.io.path.moveTo
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Runs the real watcher on a temporary folder. Native events arrive at different speeds and are sometimes merged
 * (macOS reports a new file as modified), so each step waits for the event it needs instead of a fixed delay, and
 * the watcher is known to be ready once a probe note written in a loop is reported.
 */
@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class DirectoryWatcherFileWatcherTest {
    private val vault: Path = Files.createTempDirectory(TEMP_PREFIX)
    private val watcher = DirectoryWatcherFileWatcher(
        JvmAppDispatchers(),
        ROOT_CHECK_INTERVAL,
        RESCAN_INTERVAL
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `notes and folders that change are reported relative to the vault`() = watching { changes ->
        vault.resolve(IDEAS).createDirectories()

        awaitChange(changes) {
            it == VaultChange.Created(RelativePath(IDEAS), true)
        }

        vault.resolve(NEW_NOTE).writeText(CONTENT)

        awaitChange(changes) { isCreatedOrModified(it, NEW_NOTE) }

        vault.resolve(NEW_NOTE).writeText(CONTENT + CONTENT)

        awaitChange(changes) {
            it == VaultChange.Modified(RelativePath(NEW_NOTE))
        }

        vault.resolve(NEW_NOTE).deleteIfExists()

        awaitChange(changes) {
            it == VaultChange.Deleted(RelativePath(NEW_NOTE))
        }
    }

    // The folder walked was the link itself, a file to the walk: nothing was watched, and nothing said so.
    @Test
    fun `a vault opened through a link is watched as its folder is`() {
        val link = vault.resolveSibling("${vault.fileName}-link")

        // Windows makes links only for an administrator.
        val isLinked = runCatching { Files.createSymbolicLink(link, vault) }.isSuccess
        if (!isLinked) return

        try {
            watching(link) { changes ->
                vault.resolve(SENTINEL).writeText(CONTENT)
                awaitChange(changes) { isCreatedOrModified(it, SENTINEL) }
            }
        } finally {
            link.deleteIfExists()
        }
    }

    @Test
    fun `hidden entries are not reported, files that are not notes are`() = watching { changes ->
        vault.resolve(OBSIDIAN).createDirectories()
        vault.resolve("$OBSIDIAN/workspace.md").writeText(CONTENT)
        vault.resolve(".draft.md").writeText(CONTENT)
        vault.resolve("image.png").writeText(CONTENT)
        vault.resolve(SENTINEL).writeText(CONTENT)

        val beforeSentinel = mutableListOf<VaultChange>()

        awaitChange(changes) { change ->
            isCreatedOrModified(change = change, path = SENTINEL).also {
                if (!it) beforeSentinel += change
            }
        }

        assertEquals(
            setOf(RelativePath("image.png")),
            beforeSentinel
                .filterNot { isCreatedOrModified(it, PROBE) }
                .mapNotNull {
                    (it as? VaultChange.Created)?.path ?: (it as? VaultChange.Modified)?.path
                }.toSet()
        )
    }

    @Test
    fun `a vault folder moved away while watched asks for a rescan`() = watching { changes ->
        vault.moveTo(vault.resolveSibling(vault.fileName.toString() + MOVED_SUFFIX))

        try {
            awaitChange(changes) { it == VaultChange.Overflow }
        } finally {
            vault.resolveSibling(vault.fileName.toString() + MOVED_SUFFIX).moveTo(vault)
        }
    }

    // Asked once, what changed afterwards was never seen while the vault was open.
    @Test
    fun `a vault that cannot be watched asks for a rescan again and again`() = runBlocking {
        val changes = Channel<VaultChange>(Channel.UNLIMITED)

        val collection = launch {
            watcher.watch(vaultPath = vault.resolve("Missing").toString()).collect {
                changes.send(it)
            }
        }

        assertEquals(
            List(2) { VaultChange.Overflow },
            withTimeout(TIMEOUT) { List(2) { changes.receive() } }
        )

        collection.cancel()
    }

    private suspend fun awaitChange(
        changes: Channel<VaultChange>,
        matches: (VaultChange) -> Boolean
    ) {
        withTimeout(TIMEOUT) {
            while (!matches(changes.receive())) {
                // Skip the events of earlier steps until the expected one arrives.
            }
        }
    }

    private fun CoroutineScope.startProbe(): Job = launch {
        while (true) {
            vault.resolve(PROBE).writeText(CONTENT)
            delay(PROBE_INTERVAL)
        }
    }

    private fun isCreatedOrModified(change: VaultChange, path: String): Boolean =
        change == VaultChange.Created(RelativePath(path), false) ||
            change == VaultChange.Modified(RelativePath(path))

    private fun watching(
        opened: Path = vault,
        block: suspend CoroutineScope.(Channel<VaultChange>) -> Unit
    ) = runBlocking {
        val changes = Channel<VaultChange>(Channel.UNLIMITED)

        val collection = launch(JvmAppDispatchers().io) {
            watcher.watch(vaultPath = opened.toString()).collect { changes.send(it) }
        }

        val probe = startProbe()

        awaitChange(changes) { isCreatedOrModified(it, PROBE) }

        probe.cancel()
        block(changes)
        collection.cancel()
    }

    companion object {
        private const val CONTENT = "# Note\n"
        private const val IDEAS = "Ideas"
        private const val MOVED_SUFFIX = "-moved"
        private val ROOT_CHECK_INTERVAL = 100.milliseconds
        private const val NEW_NOTE = "Ideas/New note.md"
        private const val OBSIDIAN = ".obsidian"
        private const val PROBE = "probe.md"
        private val RESCAN_INTERVAL = 100.milliseconds
        private const val SENTINEL = "sentinel.md"
        private const val TEMP_PREFIX = "notekea-watcher"
        private val PROBE_INTERVAL = 200.milliseconds
        private val TIMEOUT = 20.seconds
    }
}
