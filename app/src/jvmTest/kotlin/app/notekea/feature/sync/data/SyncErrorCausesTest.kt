package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketException
import java.nio.file.AccessDeniedException
import javax.net.ssl.SSLHandshakeException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.errors.TransportException
import org.eclipse.jgit.errors.LockFailedException
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.Daemon
import org.eclipse.jgit.transport.ReceiveCommand
import org.eclipse.jgit.transport.ReceivePack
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
            TransportException("x", SocketException("Network is unreachable")),
            LockFailedException(File(root, "index.lock")),
            AccessDeniedException("Plan.md"),
            SameNamesException(listOf("Ideas.md", "ideas.md"))
        ).map { JGitErrors.of(it) }

        assertEquals(
            listOf(
                SyncError.NotSecure,
                SyncError.Offline,
                SyncError.Busy,
                SyncError.FilesBlocked("AccessDeniedException: Plan.md"),
                SyncError.SameNames(listOf("Ideas.md", "ideas.md"))
            ),
            errors
        )
    }

    @Test
    fun `a note that cannot be read is named as the cause when a change for it comes`() {
        laptop.write("Diary.md", "Mine\n")
        runBlocking {
            git.connect(laptop.path, url, null)
            git.connect(desktop.path, url, null)
            desktop.write("Diary.md", "Changed there\n")
            git.commitAll(desktop.path, "change")
            git.push(desktop.path, null)
        }
        val diary = File(laptop, "Diary.md")
        diary.setReadable(false)

        // An administrator, and Windows, read it all the same.
        if (diary.canRead()) return

        val error = runBlocking { git.pull(laptop.path, null) }.errorOrNull()

        assertEquals(true, error is SyncError.FilesBlocked && "Diary.md" in error.message, "$error")
    }

    @Test
    fun `a repository that turns a push down keeps what it said, without the token of its address`() {
        laptop.write("Home.md", "# Home\n")

        val error = pushingTo { commands, pack ->
            pack.sendMessage("GH013: see https://ghp_secret@github.com/ana/notes/rules")
            commands.forEach { it.setResult(ReceiveCommand.Result.REJECTED_OTHER_REASON, "rule violations") }
        }.errorOrNull() as SyncError.Refused

        assertEquals(
            listOf(true, true, false),
            listOf("rule violations", "GH013: see https://github.com", "ghp_secret").map { it in error.message }
        )
    }

    private fun pushingTo(answer: (Collection<ReceiveCommand>, ReceivePack) -> Unit): Outcome<Unit, SyncError> {
        val daemon = Daemon(InetSocketAddress(InetAddress.getLoopbackAddress(), 0))

        daemon.setRepositoryResolver { _, _ -> FileRepositoryBuilder().setGitDir(remote).build() }

        daemon.setReceivePackFactory { _, repository ->
            ReceivePack(repository).apply { setPreReceiveHook { pack, commands -> answer(commands, pack) } }
        }

        daemon.getService("git-receive-pack").isEnabled = true
        daemon.start()

        return try {
            runBlocking { git.connect(laptop.path, "git://127.0.0.1:${daemon.address.port}/remote.git", null) }
        } finally {
            daemon.stop()
        }
    }
}
