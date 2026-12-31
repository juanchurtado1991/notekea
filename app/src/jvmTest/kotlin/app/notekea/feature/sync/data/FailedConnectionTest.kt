package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.events.ListenerHandle
import org.eclipse.jgit.lib.Repository
import org.eclipse.jgit.storage.file.FileRepositoryBuilder
import org.eclipse.jgit.transport.Daemon
import org.eclipse.jgit.transport.PreReceiveHook
import org.eclipse.jgit.transport.ReceiveCommand
import org.eclipse.jgit.transport.ReceivePack

class FailedConnectionTest : TwoComputers("notekea-not-connected") {
    private val isWindows = System.getProperty("os.name").startsWith("Windows")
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

    @Test
    fun `an attempt cut short by the app closing is taken back before the next sync`() {
        laptop.write("Home.md", "# Home")
        connect(laptop, url)
        fillOther("Trips/Lima.md" to "# Lima")
        val cut = File(root, "Cut")

        tryOther {
            laptop.leaveAt(cut)
            cut.write("New.md", "# New")
        }

        val synced = sync(cut)

        assertEquals(
            listOf<Any>(Outcome.Success(Unit), listOf("main"), mapOf("Home.md" to "# Home", "New.md" to "# New")),
            listOf(synced, branchesOf(remote), notesOf(url))
        )
    }

    @Test
    fun `while another Git holds the index nothing is taken back nor synced, and then all of it is`() {
        laptop.write("Home.md", "# Home")
        connect(laptop, url)
        fillOther("Home.md" to "# Their home", "Trips/Lima.md" to "# Lima")
        val lock = File(laptop, ".git/index.lock")

        val connected = tryOther { lock.createNewFile() }
        val synced = sync()
        laptop.write("New.md", "# New")
        lock.delete()
        val later = sync()

        assertEquals(
            listOf<Any?>(
                true,
                true,
                Outcome.Success(Unit),
                listOf("main"),
                mapOf("Home.md" to "# Home", "New.md" to "# New")
            ),
            listOf(connected is Outcome.Failure, synced is Outcome.Failure, later, branchesOf(remote), notesOf(url))
        )
    }

    @Test
    fun `going back that fails half way is done again, with everything written before and after`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Plan.md", "# Plan")
        connect(laptop, url)
        fillOther("Home.md" to "# Their home", "Trips/Lima.md" to "# Lima")
        val before = headOf(laptop)

        lateinit var stop: ListenerHandle

        val connected = tryOther {
            laptop.write("Home.md", "# Their home, and mine")
            laptop.write("Plan.md", "# Plan, longer")

            stop = Repository.getGlobalListenerList().addRefsChangedListener {
                val isLaptop = it.repository.directory.canonicalFile == File(laptop, ".git").canonicalFile
                val isBack = isLaptop && headOf(laptop) == before
                check(!isBack) { "Stopped" }
            }
        }

        stop.remove()
        laptop.write("Plan.md", "# Plan, longer still")
        val synced = sync()

        assertEquals(
            listOf<Any?>(
                true,
                Outcome.Success(Unit),
                listOf("main"),
                mapOf(
                    "Home (conflict).md" to "# Their home, and mine",
                    "Home.md" to "# Home",
                    "Plan (conflict).md" to "# Plan, longer",
                    "Plan.md" to "# Plan, longer still"
                )
            ),
            listOf(connected is Outcome.Failure, synced, branchesOf(remote), notesOf(url))
        )
    }

    @Test
    fun `a note another program saves while the vault goes back is kept`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Plan.md", "# Plan")
        connect(laptop, url)
        fillOther("Home.md" to "# Their home")
        lateinit var saving: ListenerHandle

        tryOther {
            laptop.write("Plan.md", "# Plan, longer")

            // Set aside, and the vault not yet back.
            saving = Repository.getGlobalListenerList().addConfigChangedListener {
                if (File(laptop, ".trash").exists() && laptop.read("Home.md") == "# Their home") {
                    laptop.write("Home.md", "# Home, saved in Obsidian")
                    laptop.write("Plan.md", "# Plan, longer still")
                }
            }
        }

        saving.remove()
        val texts = laptop.notes().values

        assertEquals(
            listOf(true, true, "# Plan, longer still"),
            listOf("# Home" in texts, "# Home, saved in Obsidian" in texts, laptop.read("Plan.md"))
        )
    }

    @Test
    fun `a note saved just before the other remote's notes, which clash, is kept as saved`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Box", "# Box")
        connect(laptop, url)
        fillOther("Box/Film.md" to "# Film")

        var isSaved = false

        val saving = Repository.getGlobalListenerList().addConfigChangedListener {
            val isBringing = "branch = main\n\tcommit" in File(laptop, ".git/config").readText()
            if (isBringing && !isSaved) laptop.write("Home.md", "# Home, saved just now").also { isSaved = true }
        }

        val connected = tryOther {}
        saving.remove()

        assertEquals(
            listOf<Any?>(true, mapOf("Box" to "# Box", "Home.md" to "# Home, saved just now")),
            listOf(connected is Outcome.Failure, laptop.notes())
        )
    }

    @Test
    fun `going back again never writes over a note edited since, even one Git was told to ignore meanwhile`() {
        laptop.write("Home.md", "# Home")
        connect(laptop, url)
        fillOther("Home.md" to "# Their home", "Trips/Lima.md" to "# Lima")
        val before = headOf(laptop)

        lateinit var stop: ListenerHandle

        tryOther {
            laptop.write("Diary.md", "# Diary")

            stop = Repository.getGlobalListenerList().addRefsChangedListener {
                val isLaptop = it.repository.directory.canonicalFile == File(laptop, ".git").canonicalFile
                val isBack = isLaptop && headOf(laptop) == before
                check(!isBack) { "Stopped" }
            }
        }

        stop.remove()
        laptop.write("Diary.md", "# Diary, longer")
        laptop.write(".gitignore", "Diary.md")
        sync()

        assertEquals("# Diary, longer", laptop.read("Diary.md"))
    }

    @Test
    fun `a link put among what was set aside leaves alone the folder it points to, and shares nothing of it`() {
        if (isWindows) return
        laptop.write("Home.md", "# Home")
        connect(laptop, url)
        fillOther("Home.md" to "# Their home")
        val before = headOf(laptop)
        val real = File(root, "Real")
        real.write("Diary.md", "# Diary")

        lateinit var stop: ListenerHandle

        tryOther {
            laptop.write("New.md", "# New")

            stop = Repository.getGlobalListenerList().addRefsChangedListener {
                val isLaptop = it.repository.directory.canonicalFile == File(laptop, ".git").canonicalFile
                val isBack = isLaptop && headOf(laptop) == before
                check(!isBack) { "Stopped" }
            }
        }

        stop.remove()
        val aside = File(laptop, ".trash/Sync not connected")
        Files.createSymbolicLink(File(aside, "Linked").toPath(), real.toPath())
        val synced = sync()

        assertEquals(
            listOf<Any?>(Outcome.Success(Unit), "# Diary", mapOf("Home.md" to "# Home", "New.md" to "# New"), false),
            listOf(synced, real.read("Diary.md"), notesOf(url), aside.exists())
        )
    }

    @Test
    fun `what the person committed with their own Git meanwhile is kept`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Old.md", "# Old")
        connect(laptop, url)
        fillOther("Trips/Lima.md" to "# Lima")

        tryOther {
            laptop.write("Home.md", "# Home, longer")
            laptop.write("New.md", "# New")
            File(laptop, "Old.md").delete()
            Git.open(laptop).use { JGitCommit.all(it, removals, "mine") }
        }

        assertEquals(mapOf("Home.md" to "# Home, longer", "New.md" to "# New"), laptop.notes())
    }

    @Test
    fun `cancelled while the push runs, or with settings that cannot be written, the vault is as it was`() {
        laptop.write("Home.md", "# Home")
        connect(laptop, url)
        fillOther("Trips/Lima.md" to "# Lima")
        val address = other.toURI().toString()
        var isKept = false

        val failed = runBlocking { git.connect(laptop.path, address, null) { error("The disk is full") } }
        val afterFailure = laptop.notes() to addressOf(laptop)

        laptop.write("New.md", "# New")

        runBlocking {
            val connecting = launch(start = CoroutineStart.LAZY) {
                git.connect(laptop.path, address, null) { isKept = true }
            }

            val push = Repository.getGlobalListenerList().addRefsChangedListener {
                if (it.repository.directory.canonicalFile == other.canonicalFile) connecting.cancel()
            }

            connecting.start()
            connecting.join()
            push.remove()
        }

        assertEquals(
            listOf<Any?>(
                true,
                mapOf("Home.md" to "# Home") to url,
                false,
                mapOf("Home.md" to "# Home", "New.md" to "# New") to url
            ),
            listOf(failed is Outcome.Failure, afterFailure, isKept, laptop.notes() to addressOf(laptop))
        )
    }

    @Test
    fun `opening the vault takes back a first connection cut short, and ends one that was kept`() {
        laptop.write("Home.md", "# Home")
        fillOther("Trips/Lima.md" to "# Lima")
        val address = other.toURI().toString()
        val cut = File(root, "Cut")

        runBlocking {
            git.connect(laptop.path, address, null) { laptop.leaveAt(cut) }
            val kept = File(root, "Kept").also { cut.copyRecursively(it) }
            git.takeBack(cut.path, null)
            git.takeBack(kept.path, address)
            git.commitAll(kept.path, "change")

            assertEquals(
                listOf(mapOf("Home.md" to "# Home"), mapOf("Home.md" to "# Home", "Trips/Lima.md" to "# Lima")),
                listOf(cut.notes(), kept.notes())
            )
        }
    }

    @Test
    fun `opening a vault with a repository of its own writes nothing in it`() {
        Git
            .init()
            .setDirectory(laptop)
            .call()
            .close()

        val files = listOf("config", "info/exclude").map { File(laptop, ".git/$it") }
        val before = files.map { if (it.exists()) it.readText() else null }

        runBlocking { git.takeBack(laptop.path, null) }

        assertEquals(before, files.map { if (it.exists()) it.readText() else null })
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

    private fun pending(): Int? = runBlocking { git.pendingChanges(laptop.path).valueOrNull() }

    private fun sync(vault: File = laptop): Outcome<Unit, SyncError> = runBlocking {
        git.commitAll(vault.path, "change")
        git.pull(vault.path, null)
        git.push(vault.path, null)
    }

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

    private fun headOf(vault: File): String? = Git.open(vault).use { it.repository.resolve("HEAD")?.name }

    private fun addressOf(vault: File): String? = Git.open(vault).use {
        it.repository.config.getString("remote", "origin", "url")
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
