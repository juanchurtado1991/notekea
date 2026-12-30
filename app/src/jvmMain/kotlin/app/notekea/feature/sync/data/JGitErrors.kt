package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.SyncError
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.eclipse.jgit.api.errors.InvalidRemoteException
import org.eclipse.jgit.api.errors.TransportException

internal object JGitErrors {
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

        causes.firstNotNullOfOrNull(::stopOf)?.let { return it }

        val messages = causes.mapNotNull {
            it.message?.lowercase()?.replace(ADDRESS, "")
        }

        val isOffline = causes.any {
            it is UnknownHostException ||
                it is ConnectException ||
                it is SocketTimeoutException ||
                it is NoRouteToHostException
        }

        val isAuth = throwable is TransportException && messages.any { isRefusal(it) }

        return when {
            isOffline -> {
                SyncError.Offline
            }

            isAuth -> {
                SyncError.AuthFailed
            }

            throwable is InvalidRemoteException -> {
                SyncError.BadAddress
            }

            else -> {
                // An address written with its token ("https://token@host") must never be shown nor logged.
                SyncError.Failed((throwable.message ?: throwable::class.simpleName.orEmpty()).replace(SECRET, "://"))
            }
        }
    }

    private fun stopOf(cause: Throwable): SyncError? = when (cause) {
        is FolderUnreadable -> SyncError.FolderUnreadable(RelativePath(cause.folder))
        is NotesGone -> SyncError.NotesGone(cause.notes.map(::RelativePath))
        else -> null
    }

    private fun isRefusal(message: String): Boolean {
        val isSaid = AUTH_WORDS.any {
            it in message
        }

        val isStatus = AUTH_STATUS.containsMatchIn(message)

        return isSaid || isStatus
    }
}
