package app.notekea.feature.sync.data

import org.eclipse.jgit.transport.RemoteRefUpdate

internal class PushRefusedException(
    status: RemoteRefUpdate.Status,
    reason: String?,
    said: String = ""
) : Exception(
        listOf("The remote refused the push $status: ${reason.orEmpty()}", said.trim()).joinToString("\n").trim()
    ) {
    /** Another computer pushed first: syncing again solves it, unlike a remote that will not take the changes. */
    val hasRemoteMoved = status in MOVED

    private companion object {
        val MOVED = setOf(
            RemoteRefUpdate.Status.REJECTED_NONFASTFORWARD,
            RemoteRefUpdate.Status.REJECTED_REMOTE_CHANGED
        )
    }
}
