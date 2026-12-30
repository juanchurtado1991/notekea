package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository

/** The person's own Git and a second Notekea, at work in the vault at the same time. */
class SyncAndOtherProgramsTest : TwoComputers("notekea-others") {
    private val isWindows = System.getProperty("os.name").startsWith("Windows")

    private fun connect(vault: File) = runBlocking { git.connect(vault.path, url, null) }

    private fun sync(vault: File) = runBlocking { SyncCycle.run(git, vault.path, null) }

    private fun start(vault: File, vararg command: String, editor: String = ":"): Process = ProcessBuilder(*command)
        .directory(vault)
        .redirectErrorStream(true)
        .apply { environment()["GIT_EDITOR"] = editor }
        .start()

    private fun File.git(vararg words: String): String {
        val program = start(this, "git", "-c", "user.name=Ana", "-c", "user.email=ana@example.com", *words)
        return program.inputStream
            .bufferedReader()
            .readText()
            .also { program.waitFor() }
            .trim()
    }

    private fun shared(note: String): String = remote.git("show", "main:$note")

    private fun waitFor(isDone: () -> Boolean) {
        while (!isDone()) Thread.sleep(PAUSE)
    }

    @Test
    fun `a Git command that takes long keeps its lock, however old it is`() {
        if (isWindows) return
        repeat(SOME) { laptop.write("N$it.md", "main $it") }
        connect(laptop)
        laptop.git("checkout", "-q", "-b", "other")
        repeat(SOME) { laptop.write("N$it.md", "other $it") }
        laptop.git("commit", "-qam", "other")
        laptop.git("checkout", "-q", "main")
        laptop.git("config", "filter.slow.smudge", "while [ ! -e ../go ]; do sleep 0.05; done; cat")
        laptop.write(".git/info/attributes", "N3.md filter=slow\n")

        val checkout = start(laptop, "git", "checkout", "other")
        waitFor { laptop.read("N2.md") == "other 2" }
        laptop.write(".git/info/attributes", "")
        File(laptop, ".git/index.lock").setLastModified(0)
        val synced = sync(laptop)
        root.write("go", "")
        checkout.inputStream.readAllBytes()
        val exit = checkout.waitFor()

        assertEquals(
            listOf<Any?>(true, 0, List(SOME) { "main $it" }),
            listOf(synced != null, exit, List(SOME) { shared("N$it.md") })
        )
    }

    @Test
    fun `a commit with its editor open for long ends as the person wrote it`() {
        if (isWindows) return
        laptop.write("Home.md", "# One")
        connect(laptop)
        laptop.write("Home.md", "# Two")
        laptop.git("config", "user.name", "Ana")
        laptop.git("config", "user.email", "ana@example.com")
        root.write("editor.sh", "echo Mine > \"$1\"; touch ../open; while [ ! -e ../go ]; do sleep 0.05; done\n")

        val commit = start(laptop, "git", "commit", "-a", editor = "sh ${root.path}/editor.sh")
        waitFor { File(root, "open").exists() }
        File(laptop, ".git/index.lock").setLastModified(0)
        val meanwhile = sync(laptop)
        root.write("go", "")
        commit.inputStream.readAllBytes()
        val exit = commit.waitFor()
        val later = sync(laptop)

        assertEquals(
            listOf<Any?>(true, 0, null, "Mine", "# Two"),
            listOf(meanwhile != null, exit, later, remote.git("log", "-1", "--format=%s", "main"), shared("Home.md"))
        )
    }

    @Test
    fun `a merge the person's Git stops half way during a sync sends no conflict marks`() {
        stopMerge()

        val pulled = runBlocking { git.pull(desktop.path, null) }
        val pushed = runBlocking { git.push(desktop.path, null) }

        assertEquals(
            listOf<Any?>(true, "# Theirs"),
            listOf(pulled is Outcome.Failure, shared("Plan.md").also { pushed.toString() })
        )
    }

    @Test
    fun `nothing is committed over a merge the person's Git left half way`() {
        stopMerge()
        val before = desktop.git("rev-parse", "HEAD")

        val committed = runBlocking { git.commitAll(desktop.path, "mine") }

        assertEquals(
            Outcome.Failure(SyncError.Interrupted) to before,
            committed to desktop.git("rev-parse", "HEAD")
        )
    }

    @Test
    fun `a merge the person's Git stops while a sync is to write the vault is left to be settled`() {
        laptop.write("Plan.md", "# One")
        connect(laptop)
        connect(desktop)
        desktop.git("checkout", "-q", "-b", "other")
        desktop.write("Plan.md", "# Another")
        desktop.git("commit", "-qam", "another")
        desktop.git("checkout", "-q", "main")
        desktop.write("Plan.md", "# Mine")
        runBlocking { git.commitAll(desktop.path, "mine") }
        laptop.write("New.md", "# New")
        sync(laptop)
        var isMerged = false

        val merging = Repository.getGlobalListenerList().addRefsChangedListener {
            if (it.repository.exactRef("refs/notekea/moving") == null || isMerged) return@addRefsChangedListener
            isMerged = true
            desktop.git("merge", "other")
        }

        val pulled = runBlocking { git.pull(desktop.path, null) }
        merging.remove()

        assertEquals(
            listOf<Any?>(Outcome.Failure(SyncError.Interrupted), true, false),
            listOf(pulled, "<<<<<<<" in desktop.read("Plan.md").orEmpty(), File(desktop, "New.md").exists())
        )
    }

    private fun stopMerge() {
        laptop.write("Plan.md", "# One")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "# Theirs")
        sync(laptop)
        desktop.write("Plan.md", "# Mine")
        runBlocking { git.commitAll(desktop.path, "mine") }
        desktop.git("pull", "--no-rebase", remote.path, "main")
    }

    @Test
    fun `a sync waits for another Notekea at work in the vault, and says so when it takes long`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        laptop.write("New.md", "# New")
        val other = start(laptop, java(), "-cp", System.getProperty("java.class.path"), OTHER, laptop.path)
        waitFor { File(root, "holding").exists() }

        val told = runCatching { runBlocking { VaultHold(PATIENCE).holding(laptop) {} } }.exceptionOrNull()
        var isDone = false
        val syncing = thread {
            sync(laptop)
            isDone = true
        }
        Thread.sleep(LONG_ENOUGH)
        val isWaiting = !isDone
        root.write("go", "")
        other.waitFor()
        syncing.join()

        assertEquals(
            listOf<Any?>(true, true, "# New"),
            listOf(told is AnotherNotekeaException, isWaiting, shared("New.md"))
        )
    }

    @Test
    fun `a lock taken after the one a killed Notekea wrote down is of another program`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        laptop.write(".git/notekea-index", "1 1")
        laptop.write(".git/index.lock", "")
        laptop.write("New.md", "# New")

        val synced = sync(laptop)

        assertEquals(SyncError.Busy to true, synced to File(laptop, ".git/index.lock").exists())
    }

    @Test
    fun `the locks of a Notekea that was killed do not stop the next one, and another program's stay`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        laptop.write("New.md", "# New")
        val others = File(laptop, ".git/refs/heads/other.lock").apply { writeText("") }
        val command = arrayOf(java(), "-cp", System.getProperty("java.class.path"), KILLED, laptop.path)
        val exit = start(laptop, *command).apply { inputStream.readAllBytes() }.waitFor()
        val left = LOCKS.filter { File(laptop, ".git/$it").exists() }

        val synced = sync(laptop)

        assertEquals(
            listOf<Any?>(1, LOCKS, null, "# New", true, emptyList<String>()),
            listOf(
                exit,
                left,
                synced,
                shared("New.md"),
                others.exists(),
                LOCKS.filter { File(laptop, ".git/$it").exists() }
            )
        )
    }

    // The program saves only while the version has both its names. Only a loss can fail, never the timing.
    @Test
    fun `what another program saves in a version while it is settled is kept, whatever is chosen`() {
        val versions = File(laptop, "Plan (conflict).md")

        val lost = Git.init().setDirectory(laptop).call().use { repository ->
            listOf(ConflictChoice.MINE to "Plan.md", ConflictChoice.BOTH to "Plan (mine).md").filter { (choice, name) ->
                (1..ROUNDS).any { round ->
                    val named = File(laptop, name)
                    val saved = File(root, "Saved.md").apply { writeText("# Saved $round") }
                    named.delete()
                    laptop.write("Plan.md", "# Theirs")
                    laptop.write(versions.name, "# Mine")
                    val isSettled = AtomicBoolean(false)

                    val program = thread {
                        while (!isSettled.get() && !isSame(named, versions)) Thread.onSpinWait()
                        Files.move(saved.toPath(), versions.toPath(), StandardCopyOption.ATOMIC_MOVE)
                    }

                    ConflictSettling(repository).settle(RelativePath("Plan.md"), choice)
                    isSettled.set(true)
                    program.join()
                    laptop.listFiles().orEmpty().none { it.isFile && it.readText() == "# Saved $round" }
                }
            }
        }

        assertEquals(emptyList(), lost)
    }

    private fun isSame(one: File, other: File): Boolean = try {
        Files.isSameFile(one.toPath(), other.toPath())
    } catch (_: IOException) {
        false
    }

    private fun java(): String = File(System.getProperty("java.home"), "bin/java").path

    private companion object {
        const val ROUNDS = 300
        const val SOME = 6
        const val PAUSE = 10L
        const val LONG_ENOUGH = 1000L
        val PATIENCE = 200.milliseconds
        const val OTHER = "app.notekea.feature.sync.data.OtherNotekea"
        const val KILLED = "app.notekea.feature.sync.data.KilledNotekea"
        val LOCKS = listOf("index.lock", "HEAD.lock", "config.lock", "refs/heads/main.lock")
    }
}

/** Holds the vault until it is told to go on. */
object OtherNotekea {
    @JvmStatic
    fun main(arguments: Array<String>): Unit = runBlocking {
        val vault = File(arguments.first())
        VaultHold().holding(vault) {
            File(vault.parentFile, "holding").writeText("")
            while (!File(vault.parentFile, "go").exists()) Thread.sleep(1)
        }
    }
}

/** Dies while it holds every lock a sync takes. */
object KilledNotekea {
    @JvmStatic
    fun main(arguments: Array<String>): Unit = runBlocking {
        val vault = File(arguments.first())
        VaultHold().holding(vault) {
            listOf("HEAD.lock", "config.lock", "refs/heads/main.lock").forEach { File(vault, ".git/$it").writeText("") }
            Git.open(vault).use { git -> HeldIndex.of(git.repository) { Runtime.getRuntime().halt(1) } }
        }
    }
}
