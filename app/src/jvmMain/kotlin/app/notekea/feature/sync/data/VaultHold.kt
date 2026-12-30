package app.notekea.feature.sync.data

import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.StandardOpenOption
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.eclipse.jgit.lib.Constants

/**
 * One operation at a time over a vault, also among two Notekeas open at once. The system lets go of its lock when a
 * program dies, so whoever holds it knows that what an earlier one left is nobody's.
 */
internal class VaultHold(private val patience: Duration = PATIENCE) {
    private val mutexes = ConcurrentHashMap<String, Mutex>()

    suspend fun <T> holding(vault: File, block: suspend () -> T): T {
        val gitDir = File(vault, Constants.DOT_GIT)

        return mutexes.computeIfAbsent(gitDir.canonicalPath) { Mutex() }.withLock {
            FileChannel.open(File(gitDir, LOCK).toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE).use {
                val isTold = isLocked(it)
                val left = LeftLocks(gitDir)
                if (isTold) left.clear()

                left.begin()

                try {
                    block()
                } finally {
                    left.end()
                }
            }
        }
    }

    // False on a disk that has no locks, as some shared over a network: nothing is told there, so nothing is cleared.
    private suspend fun isLocked(channel: FileChannel): Boolean = try {
        withTimeoutOrNull(patience) {
            while (lockOf(channel) == null) delay(PAUSE)
        } ?: throw AnotherNotekeaException()

        true
    } catch (exception: AnotherNotekeaException) {
        throw exception
    } catch (_: IOException) {
        false
    }

    private fun lockOf(channel: FileChannel): FileLock? = try {
        channel.tryLock()
    } catch (_: OverlappingFileLockException) {
        null
    }

    private companion object {
        const val LOCK = "notekea-lock"
        val PAUSE = 100.milliseconds

        // Longer than what the other one does with the vault's files, shorter than sending them.
        val PATIENCE = 10.seconds
    }
}
