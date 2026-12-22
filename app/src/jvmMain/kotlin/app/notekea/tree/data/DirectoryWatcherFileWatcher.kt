package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.HiddenSkippingFileTreeVisitor
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.FileWatcher
import app.notekea.tree.domain.VaultChange
import co.touchlab.kermit.Logger
import io.methvin.watcher.DirectoryChangeEvent
import io.methvin.watcher.DirectoryWatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.slf4j.helpers.NOPLogger
import java.io.IOException
import java.nio.file.Path
import java.util.concurrent.Executors
import kotlin.io.path.Path
import kotlin.io.path.isDirectory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * [FileWatcher] on directory-watcher, with native events on every desktop. Collecting the flow returns once every
 * folder is registered. Hidden entries are never reported; lost events report [VaultChange.Overflow]. The vault folder
 * itself is checked every [rootCheckInterval]: native watchers do not see it move.
 */
class DirectoryWatcherFileWatcher(
    private val dispatchers: AppDispatchers,
    private val rootCheckInterval: Duration = ROOT_CHECK_INTERVAL
) : FileWatcher {
    override fun watch(vaultPath: String): Flow<VaultChange> = callbackFlow {
        val root = Path(vaultPath)

        val watcher = if (root.isDirectory()) {
            buildWatcher(vaultPath) { trySend(it) }
        } else {
            null
        }

        val eventLoop = Executors.newSingleThreadExecutor { task ->
            Thread(task, THREAD_NAME).apply { isDaemon = true }
        }

        watcher?.watchAsync(eventLoop)?.whenComplete { _, error ->
            if (error != null) {
                // Said in the log: the tree is read once more and then follows nothing, which nothing told.
                logger.w(error) { STOPPED_MESSAGE }
                trySend(VaultChange.Overflow)
            }
        }
            ?: trySend(VaultChange.Overflow)

        if (watcher != null) {
            launch {
                while (root.isDirectory()) delay(rootCheckInterval)
                trySend(VaultChange.Overflow)
            }
        }

        awaitClose {
            watcher?.close()
            eventLoop.shutdown()
        }
    }.buffer(capacity = Channel.UNLIMITED).flowOn(dispatchers.io)

    // Watched where it really is: a vault opened through a link would be walked as a file, and no folder watched.
    private fun buildWatcher(vaultPath: String, onChange: (VaultChange) -> Unit): DirectoryWatcher? = try {
        val root = Path(vaultPath).toRealPath()

        DirectoryWatcher
            .builder()
            .path(root)
            .fileHashing(false)
            .fileTreeVisitor(HiddenSkippingFileTreeVisitor())
            .logger(NOPLogger.NOP_LOGGER)
            .listener { event -> changeOf(root, event)?.let(onChange) }
            .build()
    } catch (exception: IOException) {
        logger.w(exception) { STOPPED_MESSAGE }
        null
    }

    private fun changeOf(root: Path, event: DirectoryChangeEvent): VaultChange? {
        if (event.eventType() == DirectoryChangeEvent.EventType.OVERFLOW) {
            return VaultChange.Overflow
        }

        val path = relativePathOf(
            root,
            event.path() ?: return null
        ) ?: return VaultChange.Overflow

        return when {
            path.isHidden -> {
                null
            }

            event.eventType() == DirectoryChangeEvent.EventType.DELETE -> {
                VaultChange.Deleted(path)
            }

            event.eventType() == DirectoryChangeEvent.EventType.CREATE -> {
                VaultChange.Created(path, event.isDirectory)
            }

            event.isDirectory -> {
                null
            }

            else -> {
                VaultChange.Modified(path)
            }
        }
    }

    /**
     * The path inside the vault with `/` separators; null for the vault folder itself, which only a rescan can judge.
     */
    private fun relativePathOf(root: Path, path: Path): RelativePath? {
        val relative = root.relativize(path)

        val segments = relative.map { it.toString() }.filter { it.isNotEmpty() }

        return if (segments.isEmpty()) {
            null
        } else {
            RelativePath(segments.joinToString(RelativePath.SEPARATOR))
        }
    }

    companion object {
        private const val THREAD_NAME = "notekea-file-watcher"
        private const val STOPPED_MESSAGE = "The vault's folder is no longer watched for changes"
        private val logger = Logger.withTag("FileWatcher")
        private val ROOT_CHECK_INTERVAL = 2.seconds
    }
}
