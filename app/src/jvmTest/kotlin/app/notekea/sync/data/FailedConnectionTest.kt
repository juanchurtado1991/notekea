package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.Daemon
import org.eclipse.jgit.transport.PreReceiveHook
import org.eclipse.jgit.transport.ReceiveCommand
import org.eclipse.jgit.transport.ReceivePack
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A vault that syncs with one remote and tries another that can be read and takes no push: the vault stays as it was,
 * and nothing of the other remote reaches its own.
 */
class FailedConnectionTest : TwoComputers("notekea-not-connected") {
    private val other = File(root, "other.git")

    @Test
    fun `another remote that refuses the push leaves the vault, its branch and its own remote as they were`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Plan.md", "# Plan")
        laptop.write("Old.md", "# Old")
        connect(laptop, url)
        laptop.write("Plan.md", "# Plan of mine")
        fillOther("Home.md" to "# Their home", "Plan.md" to "# Their plan", "Trips/Lima.md" to "# Lima")

        val connected = tryOther {}
        val after = laptop.notes()
        val pending = pending()
        val synced = sync()

        assertEquals(
            listOf<Any?>(
                true,
                mapOf("Home.md" to "# Home", "Old.md" to "# Old", "Plan.md" to "# Plan of mine"),
                1,
                Outcome.Success(Unit),
                listOf("main"),
                after
            ),
            listOf(connected is Outcome.Failure, after, pending, synced, branchesOf(remote), notesOf(url))
        )
    }

    @Test
    fun `what is written while the other remote answers is kept`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Plan.md", "# Plan")
        laptop.write("Old.md", "# Old")
        connect(laptop, url)
        fillOther("Home.md" to "# Their home", "Trips/Lima.md" to "# Lima", "Trips/Rome.md" to "# Rome")

        tryOther {
            laptop.write("Home.md", "# Their home, and mine")
            laptop.write("Plan.md", "# Plan, longer")
            laptop.write("New.md", "# New")
            laptop.write("Trips/Lima.md", "# Lima, and mine")
            File(laptop, "Old.md").delete()
        }

        assertEquals(
            mapOf(
                "Home (conflict).md" to "# Their home, and mine",
                "Home.md" to "# Home",
                "New.md" to "# New",
                "Plan.md" to "# Plan, longer",
                "Trips/Lima.md" to "# Lima, and mine"
            ),
            laptop.notes()
        )
    }

    // The settings an attempt keeps, put back as they were at the push: what the app leaves when it is closed there.
    @Test
    fun `an attempt cut short by the app closing is taken back before the next sync`() {
        laptop.write("Home.md", "# Home")
        connect(laptop, url)
        fillOther("Trips/Lima.md" to "# Lima")
        val cut = File(root, "Cut")

        tryOther {
            laptop.copyRecursively(cut)
            cut.write("New.md", "# New")
        }

        val synced = sync(cut)

        assertEquals(
            listOf<Any>(Outcome.Success(Unit), listOf("main"), mapOf("Home.md" to "# Home", "New.md" to "# New")),
            listOf(synced, branchesOf(remote), notesOf(url))
        )
    }

    @Test
    fun `an address that cannot be read leaves what is known of the vault's own remote`() {
        laptop.write("Home.md", "# Home")
        connect(laptop, url)

        val connected = connect(laptop, File(root, "missing.git").toURI().toString())

        assertEquals(true to 0, (connected is Outcome.Failure) to pending())
    }

    private fun connect(vault: File, to: String): Outcome<Unit, SyncError> = runBlocking {
        git.connect(vault.path, to, null)
    }

    private fun pending(): Int = runBlocking { git.pendingChanges(laptop.path) }

    private fun sync(vault: File = laptop): Outcome<Unit, SyncError> = runBlocking {
        git.commitAll(vault.path, "change")
        git.pull(vault.path, null)
        git.push(vault.path, null)
    }

    // The other remote, on `master`, from the desktop's vault.
    private fun fillOther(vararg notes: Pair<String, String>) {
        listOf(desktop to false, other to true).forEach { (folder, isBare) ->
            Git
                .init()
                .setBare(isBare)
                .setDirectory(folder)
                .setInitialBranch("master")
                .call()
                .close()
        }

        notes.forEach { (path, text) -> desktop.write(path, text) }
        connect(desktop, other.toURI().toString())
    }

    // Served by Git's own daemon, which gives everything and refuses every push, after [onPush].
    private fun tryOther(onPush: () -> Unit): Outcome<Unit, SyncError> {
        val daemon = Daemon(InetSocketAddress(InetAddress.getLoopbackAddress(), 0))
        daemon.setRepositoryResolver { _, _ -> FileRepositoryBuilder().setGitDir(other).build() }
        daemon.getService("git-receive-pack").isEnabled = true

        daemon.setReceivePackFactory { _, repository ->
            ReceivePack(repository).apply {
                preReceiveHook = PreReceiveHook { _, commands ->
                    onPush()
                    commands.forEach { it.setResult(ReceiveCommand.Result.REJECTED_OTHER_REASON, "protected") }
                }
            }
        }

        daemon.start()

        return try {
            connect(laptop, "git://127.0.0.1:${daemon.address.port}/other.git")
        } finally {
            daemon.stop()
        }
    }

    private fun branchesOf(repository: File): List<String> = Git.open(repository).use { git ->
        git.branchList().call().map { it.name.removePrefix("refs/heads/") }
    }

    private fun notesOf(address: String): Map<String, String> {
        val folder = File(root, "Imported").apply { mkdirs() }
        connect(folder, address)
        return folder.notes()
    }

    private fun File.notes(): Map<String, String> = walkTopDown()
        .onEnter { !it.name.startsWith(".") }
        .filter { it.isFile }
        .associate { it.relativeTo(this).invariantSeparatorsPath to it.readText() }
        .toSortedMap()
}
