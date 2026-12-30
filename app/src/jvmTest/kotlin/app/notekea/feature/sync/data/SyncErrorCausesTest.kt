package app.notekea.feature.sync.data

import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.AccessDeniedException
import javax.net.ssl.SSLHandshakeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.errors.TransportException
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.transport.RemoteRefUpdate.Status

class SyncErrorCausesTest : TwoComputers("notekea-causes") {
    @Test
    fun `an address with no repository says so`() {
        laptop.write("Plan.md", "# Plan\n")

        val outcome = runBlocking { git.connect(laptop.path, File(root, "gone.git").toURI().toString(), null) }

        assertEquals(SyncError.NotFound, outcome.errorOrNull())
    }

    @Test
    fun `a repository that takes no changes is told from a sync that failed`() {
        val refused = listOf(
            PushRefusedException(Status.REJECTED_OTHER_REASON, "protected branch"),
            PushRefusedException(Status.REJECTED_NONFASTFORWARD, null),
            PushRefusedException(Status.REJECTED_REMOTE_CHANGED, null)
        ).map { JGitErrors.of(it)::class }

        assertEquals(listOf(SyncError.Refused::class, SyncError.Failed::class, SyncError.Failed::class), refused)
    }

    @Test
    fun `each cause is told by its type, whatever its words`() {
        val errors = listOf(
            TransportException("x", SSLHandshakeException("x")),
            LockFailedException(File(root, "index.lock")),
            AccessDeniedException("Plan.md"),
            SameNamesException(listOf("Ideas.md", "ideas.md"))
        ).map { JGitErrors.of(it) }

        assertEquals(
            listOf(
                SyncError.NotSecure,
                SyncError.Busy,
                SyncError.FilesBlocked,
                SyncError.SameNames(listOf("Ideas.md", "ideas.md"))
            ),
            errors
        )
    }
}
