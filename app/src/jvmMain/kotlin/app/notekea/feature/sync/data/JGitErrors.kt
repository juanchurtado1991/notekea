package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.SyncError
import co.touchlab.kermit.Logger
import java.io.FileNotFoundException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.file.FileSystemException
import javax.net.ssl.SSLException
import org.eclipse.jgit.api.errors.InvalidRemoteException
import org.eclipse.jgit.api.errors.TransportException
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.errors.NoRemoteRepositoryException

internal object JGitErrors {
    private const val LOG_TAG = "JGitErrors"
    private const val CAUSED_BY = " < "
    private val logger = Logger.withTag(LOG_TAG)

    private val AUTH_WORDS = listOf(
        "not authorized",
        "authentication",
        "not permitted on",
        "auth fail"
    )
    private val AUTH_STATUS = Regex("\\b40[13]\\b")
    private val SECRET = Regex("://[^@/\\s]+@")

    // An address in a message is stripped, as its path may hold "401" or "403".
    private val ADDRESS = Regex("'?[a-z][a-z0-9+.-]*:/\\S*")

    fun of(throwable: Throwable): SyncError {
        val causes = generateSequence(throwable) { it.cause }.toList()

        val messages = causes.mapNotNull {
            it.message?.lowercase()?.replace(ADDRESS, "")
        }

        val isOffline = causes.any {
            it is UnknownHostException ||
                it is SocketException ||
                it is SocketTimeoutException
        }

        // JGit reads a note as a stream, which tells one it may not open as not found.
        val blocked = causes.firstOrNull { it is FileSystemException || it is FileNotFoundException }

        val isAuth = throwable is TransportException && messages.any { isRefusal(it) }

        logger.w { "Git failed: ${causes.joinToString(CAUSED_BY) { it::class.simpleName.orEmpty() }}" }

        return when {
            isOffline -> {
                SyncError.Offline
            }

            causes.any { it is SSLException } -> {
                SyncError.NotSecure
            }

            throwable is FolderUnreadable -> {
                SyncError.FolderUnreadable(RelativePath(throwable.folder))
            }

            throwable is NotesGone -> {
                SyncError.NotesGone(throwable.notes.map(::RelativePath))
            }

            throwable is NoBranchException -> {
                SyncError.NoBranch
            }

            throwable is BranchTakenException -> {
                SyncError.BranchTaken(throwable.current, throwable.taken)
            }

            throwable is SameNamesException -> {
                SyncError.SameNames(throwable.names)
            }

            throwable is LongNamesException -> {
                SyncError.LongNames(throwable.names)
            }

            throwable is UnfinishedMergeException -> {
                SyncError.Interrupted
            }

            throwable is LeftByGitException -> {
                SyncError.LeftByGit
            }

            throwable is LinkedCopyException -> {
                SyncError.LinkedCopy
            }

            throwable is AnotherNotekeaException -> {
                SyncError.AnotherNotekea
            }

            throwable is PushRefusedException && !throwable.hasRemoteMoved -> {
                SyncError.Refused(shown(causes))
            }

            causes.any { it is NoRemoteRepositoryException } -> {
                SyncError.NotFound
            }

            causes.any { it is LockFailedException } -> {
                SyncError.Busy
            }

            blocked != null -> {
                SyncError.FilesBlocked("${blocked::class.simpleName}: ${shown(listOf(blocked))}")
            }

            isAuth -> {
                SyncError.AuthFailed
            }

            throwable is InvalidRemoteException -> {
                SyncError.BadAddress
            }

            else -> {
                SyncError.Failed(shown(causes))
            }
        }
    }

    // An address written with its token ("https://token@host") must never be shown nor logged.
    private fun shown(causes: List<Throwable>): String = causes
        .map { it.message ?: it::class.simpleName.orEmpty() }
        .distinct()
        .joinToString("\n")
        .replace(SECRET, "://")

    private fun isRefusal(message: String): Boolean {
        val isSaid = AUTH_WORDS.any {
            it in message
        }

        val isStatus = AUTH_STATUS.containsMatchIn(message)

        return isSaid || isStatus
    }
}
