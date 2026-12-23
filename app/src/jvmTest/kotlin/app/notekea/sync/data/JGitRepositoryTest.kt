package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.errors.TransportException
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.Daemon
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.UnknownHostException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Sync on real repositories: two vaults of one remote, a bare repository on disk (`file://`, no network), through
 * [JGitRepository] as the app uses it.
 */
class JGitRepositoryTest : TwoComputers("notekea-sync") {
    private fun sync(vault: File): Outcome<Unit, SyncError> = runBlocking {
        git.commitAll(vault.path, "change")
        val pulled = git.pull(vault.path, null)
        git.push(vault.path, null)
        pulled
    }

    // Code review, 2026-11-14: connecting pushed even with nothing to push, so a repository the person can only read
    // failed to import after its notes had been brought. Git's own daemon serves it here, which takes no pushes.
    @Test
    fun `a repository that takes no pushes still connects when there is nothing to push`() = runBlocking {
        laptop.write("Home.md", "# Home")

        git.connect(laptop.path, url, null)

        val daemon = Daemon(InetSocketAddress(InetAddress.getLoopbackAddress(), 0))

        daemon.setRepositoryResolver { _, _ ->
            FileRepositoryBuilder().setGitDir(remote).build()
        }

        daemon.start()
        val imported = File(root, "Read only").apply { mkdirs() }

        val connected = try {
            git.connect(
                imported.path,
                "git://127.0.0.1:${daemon.address.port}/remote.git",
                null
            )
        } finally {
            daemon.stop()
        }

        assertEquals(
            listOf<Any?>(true, "# Home"),
            listOf<Any?>(connected is Outcome.Success, imported.read("Home.md"))
        )
    }

    private fun emptyRemote(name: String): File = File(root, name).also {
        Git
            .init()
            .setBare(true)
            .setDirectory(it)
            .setInitialBranch("main")
            .call()
            .close()
    }

    private fun imported(from: String): Map<String, String?> = runBlocking {
        val folder = Files.createTempDirectory(root.toPath(), "imported").toFile()
        git.connect(folder.path, from, null)
        listOf("Home.md", "Plan.md").associateWith { folder.read(it) }
    }

    @Test
    fun `a vault synced before sends everything to the new, empty repository it is connected to`() = runBlocking {
        laptop.write("Home.md", "# Home")
        git.connect(laptop.path, url, null)
        val other = emptyRemote("other.git").toURI().toString()

        val connected = git.connect(laptop.path, other, null)

        assertEquals(
            listOf<Any?>(Outcome.Success(Unit), 0, mapOf("Home.md" to "# Home", "Plan.md" to null)),
            listOf<Any?>(connected, git.pendingChanges(laptop.path), imported(from = other))
        )
    }

    @Test
    fun `a repository emptied at its host gets everything again, also from a vault cloned with Git`() = runBlocking {
        laptop.write("Home.md", "# Home")
        git.connect(laptop.path, url, null)

        // As `git clone` leaves it.
        Git.open(laptop).use {
            it.repository.updateRef("refs/remotes/origin/HEAD").link("refs/remotes/origin/main")
        }

        laptop.write("Plan.md", "# Plan")
        val before = sync(laptop) to imported(from = url)
        remote.deleteRecursively()
        emptyRemote(remote.name)
        val after = sync(laptop) to imported(from = url)

        val everything = Outcome.Success(Unit) to mapOf("Home.md" to "# Home", "Plan.md" to "# Plan")
        assertEquals(listOf<Any?>(everything, everything), listOf<Any?>(before, after))
    }

    @Test
    fun `a new address that cannot be reached leaves the vault syncing with its own`() = runBlocking {
        laptop.write("Home.md", "# Home")
        git.connect(laptop.path, url, null)

        val connected = git.connect(laptop.path, File(root, "missing.git").toURI().toString(), null)
        laptop.write("Plan.md", "# Plan")
        sync(laptop)

        assertEquals(
            listOf<Any?>(true, mapOf("Home.md" to "# Home", "Plan.md" to "# Plan")),
            listOf<Any?>(connected is Outcome.Failure, imported(from = url))
        )
    }

    // Import a vault from a repository (2026-11-14): connecting a new, empty folder brings everything the remote has.
    @Test
    fun `an empty folder connected to a repository gets all of its notes and folders`() = runBlocking {
        laptop.write("Recipes/Arepas.md", "# Arepas")

        laptop.write("Home.md", "# Home")

        git.connect(laptop.path, url, null)

        val imported = File(root, "Imported").apply { mkdirs() }

        val connected = git.connect(imported.path, url, null)

        assertEquals(
            listOf<Any?>(true, "# Arepas", "# Home", 0),
            listOf<Any?>(
                connected is Outcome.Success,
                imported.read("Recipes/Arepas.md"),
                imported.read("Home.md"),
                git.pendingChanges(imported.path)
            )
        )
    }

    @Test
    fun `a vault connected to an empty remote reaches a second vault, and an edit comes back on pull`() {
        laptop.write("Ideas/Plan.md", "# Plan\n")

        laptop.write("Plan.md.notekea-tmp", "half a save")

        runBlocking {
            git.connect(laptop.path, url, null)
            git.connect(desktop.path, url, null)
        }

        laptop.write("Ideas/Plan.md", "# Plan\n\nBuy seeds.\n")

        sync(laptop)
        val pulled = sync(desktop)

        assertEquals(
            listOf<Any?>("# Plan\n\nBuy seeds.\n", null, Outcome.Success(Unit), emptyList<RelativePath>()),
            listOf(
                desktop.read("Ideas/Plan.md"),
                desktop.read("Plan.md.notekea-tmp"),
                pulled,
                runBlocking { git.conflicts(desktop.path) }
            )
        )
    }

    @Test
    fun `a note changed on both sides keeps the remote's version and ours beside it, and each choice settles it`() {
        laptop.write("Plan.md", "first\n")

        runBlocking {
            git.connect(laptop.path, url, null)
            git.connect(desktop.path, url, null)
        }

        laptop.write("Plan.md", "laptop\n")

        laptop.write("Other.md", "only on the laptop\n")

        sync(laptop)

        desktop.write("Plan.md", "desktop\n")

        val pulled = sync(desktop)
        val conflicts = runBlocking { git.conflicts(desktop.path) }

        val texts = listOf(
            desktop.read("Plan.md"),
            desktop.read("Plan (conflict).md"),
            desktop.read("Other.md")
        )

        runBlocking {
            git.resolve(desktop.path, RelativePath("Plan.md"), ConflictChoice.BOTH)
        }

        assertEquals(
            listOf<Any?>(
                Outcome.Success(Unit),
                listOf(RelativePath("Plan.md")),
                listOf("laptop\n", "desktop\n", "only on the laptop\n"),
                "desktop\n",
                emptyList<RelativePath>()
            ),
            listOf(
                pulled,
                conflicts,
                texts,
                desktop.read("Plan (mine).md"),
                runBlocking { git.conflicts(desktop.path) }
            )
        )
    }

    @Test
    fun `keep mine puts our version in the note, keep theirs drops it`() {
        desktop.write("A.md", "theirs\n")

        desktop.write("A (conflict).md", "mine\n")

        desktop.write("B.md", "theirs\n")

        desktop.write("B (conflict).md", "mine\n")

        runBlocking { git.connect(desktop.path, url, null) }

        runBlocking {
            git.resolve(desktop.path, RelativePath("A.md"), ConflictChoice.MINE)
            git.resolve(desktop.path, RelativePath("B.md"), ConflictChoice.THEIRS)
        }

        assertEquals(
            listOf<String?>("mine\n", null, "theirs\n", null),
            listOf("A.md", "A (conflict).md", "B.md", "B (conflict).md").map {
                desktop.read(it)
            }
        )
    }

    @Test
    fun `changes not pushed are counted, and none once they are`() {
        laptop.write("Plan.md", "first\n")

        runBlocking { git.connect(laptop.path, url, null) }

        laptop.write("Plan.md", "second\n")

        laptop.write("New.md", "new\n")

        val before = runBlocking { git.pendingChanges(laptop.path) }

        runBlocking { git.commitAll(laptop.path, "edit") }

        val committed = runBlocking { git.pendingChanges(laptop.path) }
        sync(laptop)

        assertEquals(
            listOf(2, 2, 0),
            listOf(
                before,
                committed,
                runBlocking { git.pendingChanges(laptop.path) }
            )
        )
    }

    @Test
    fun `a new vault joins a remote whose history is on master`() {
        val other = File(root, "Other")

        Git
            .cloneRepository()
            .setURI(url)
            .setDirectory(other)
            .call()
            .use { clone ->
                File(other, "Old.md").writeText("old\n")

                clone.add().addFilepattern(".").call()

                clone
                    .commit()
                    .setMessage("old")
                    .setAuthor("A", "a@b")
                    .call()

                clone
                    .push()
                    .setRemote("origin")
                    .add("master")
                    .call()
            }

        laptop.write("New.md", "new\n")

        runBlocking { git.connect(laptop.path, url, null) }

        val branch = Git.open(laptop).use { it.repository.branch }

        assertEquals(
            listOf<Any?>("master", "old\n", "new\n"),
            listOf(branch, laptop.read("Old.md"), laptop.read("New.md"))
        )
    }

    @Test
    fun `a refused token, no network and other failures are told apart`() {
        assertEquals(
            listOf(SyncError.AuthFailed, SyncError.Offline, SyncError.Failed("boom")),
            listOf(
                JGitErrors.of(TransportException("https://x: not authorized")),
                JGitErrors.of(TransportException("https://x", UnknownHostException("x"))),
                JGitErrors.of(IllegalStateException("boom"))
            )
        )
    }

    // CI on Windows, 2026-11-11: Git for Windows sets core.autocrlf, and JGit honors it, so a pulled note came back
    // with CRLF line ends. A vault keeps its notes' bytes as they were written.
    @Test
    fun `a note keeps its line ends on a computer whose Git converts them`() {
        laptop.write("Ideas/Plan.md", "# Plan\n\nBuy seeds.\n")

        runBlocking { git.connect(laptop.path, url, null) }

        Git
            .init()
            .setDirectory(desktop)
            .setInitialBranch("main")
            .call()
            .use {
                it.repository.config.setString("core", null, "autocrlf", "true")
                it.repository.config.save()
            }

        runBlocking { git.connect(desktop.path, url, null) }

        assertEquals(
            "# Plan\n\nBuy seeds.\n",
            desktop.read("Ideas/Plan.md")
        )
    }
}
