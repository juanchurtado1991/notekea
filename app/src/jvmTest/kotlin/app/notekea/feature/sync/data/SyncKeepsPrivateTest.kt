package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.FileLimits
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.RepairChoice
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository

/** What the vault's rules keep on this computer never reaches the remote, whatever the other devices do. */
class SyncKeepsPrivateTest : TwoComputers("notekea-private") {
    private val isWindows = System.getProperty("os.name").startsWith("Windows")

    private fun connect(vault: File) = runBlocking { git.connect(vault.path, url, null) }

    private fun sync(vault: File) = runBlocking { SyncCycle.run(git, vault.path, null) }

    private fun resolve(note: String, choice: ConflictChoice) =
        runBlocking { git.resolve(desktop.path, RelativePath(note), choice) }

    private fun shared(): Map<String, String> = Git.open(remote).use { bare ->
        val repository = bare.repository
        val main = repository.resolve("refs/heads/main")
        GitTree.filesOf(repository, main).mapValues { repository.open(it.value.blob).bytes.decodeToString() }
    }

    private fun secrets(): List<String> = shared().filterValues { SECRET in it }.keys.sorted()

    // Git reads both so where this is its default, on macOS and Windows; its library does not.
    @Test
    fun `rules in other capitals or after a byte order mark keep out what Git says they do`() {
        val shared = listOf("private/\n" to true, "\uFEFFPrivate/\n" to false).map { (rules, isCaseIgnored) ->
            listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
            makeRemote()
            Git.init().setDirectory(laptop).setInitialBranch("main").call().use {
                it.repository.config.setBoolean("core", null, "ignorecase", isCaseIgnored)
                it.repository.config.save()
            }
            laptop.write(".gitignore", rules)
            laptop.write("Private/Diary.md", SECRET)
            connect(laptop)
            shared().keys
        }

        assertEquals(List(2) { setOf(".gitignore") }, shared)
    }

    @Test
    fun `what a list of ignored files kept out stays here when the list is lost, until the person shares it`() {
        laptop.write(".gitignore", "Private/\n")
        laptop.write("Private/Diary.md", SECRET)
        connect(laptop)
        File(laptop, ".gitignore").delete()

        sync(laptop)
        sync(laptop)
        val meanwhile = secrets()
        val told = runBlocking { git.keptHere(laptop.path) }
        runBlocking { git.acknowledgeKeptHere(laptop.path, told, isShared = true) }
        laptop.write("Private/Later.md", "# Later")
        sync(laptop)

        assertEquals(
            listOf<Any>(emptyList<String>(), listOf("Private"), setOf("Private/Diary.md", "Private/Later.md")),
            listOf(meanwhile, told.map { it.value }, shared().keys)
        )
    }

    @Test
    fun `a new note in a folder the person keeps here is not shared, whoever lost the list`() {
        val lost = mapOf<String, () -> Unit>(
            "another device" to {
                laptop.write(".gitignore", "Other/\n")
                sync(laptop)
            },
            "the person's own Git" to {
                laptop.write(".gitignore", "Other/\n")
                sync(laptop)
                desktop.git("pull", "--no-rebase", remote.path, "main")
            },
            "another program" to { File(desktop, ".gitignore").delete() }
        )

        val found = lost.mapValues { (_, lose) ->
            listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
            makeRemote()
            laptop.write(".gitignore", "Private/\n")
            connect(laptop)
            connect(desktop)
            desktop.write("Private/Diary.md", SECRET)
            sync(desktop)
            lose()
            sync(desktop)
            val told = runBlocking { git.keptHere(desktop.path) }
            runBlocking { git.acknowledgeKeptHere(desktop.path, told, isShared = false) }
            desktop.write("Private/Tomorrow.md", SECRET)
            repeat(2) { sync(desktop) }
            told.map { it.value } to secrets()
        }

        assertEquals(lost.mapValues { listOf("Private") to emptyList() }, found)
    }

    @Test
    fun `what a pull uncovered is asked about once`() {
        laptop.write(".gitignore", "Private/\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", "# Diary")
        sync(desktop)
        laptop.write(".gitignore", "Other/\n")
        sync(laptop)
        sync(desktop)

        val told = runBlocking { git.keptHere(desktop.path) }
        runBlocking { git.acknowledgeKeptHere(desktop.path, told, isShared = true) }
        sync(desktop)

        val again = runBlocking { git.keptHere(desktop.path) }
        assertEquals(
            Triple(listOf("Private"), emptyList<RelativePath>(), true),
            Triple(told.map { it.value }, again, "Private/Diary.md" in shared())
        )
    }

    @Test
    fun `a list the person's own Git shortened between the commit and the pull still counts`() {
        laptop.write(".gitignore", "Private/\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", SECRET)
        runBlocking { git.commitAll(desktop.path, "before") }
        laptop.write(".gitignore", "Other/\n")
        sync(laptop)
        desktop.git("pull", "--no-rebase", remote.path, "main")

        runBlocking { git.pull(desktop.path, null) }
        repeat(2) { sync(desktop) }

        assertEquals(emptyList(), secrets())
    }

    @Test
    fun `a conflict copy the vault's rules keep out stays private when both versions are kept, and it is said`() {
        laptop.write(".gitignore", "*(conflict)*\n")
        laptop.write("Plan.md", "# Plan")
        connect(laptop)
        connect(desktop)
        desktop.write("Plan (conflict).md", SECRET)
        sync(desktop)

        val isTold = runBlocking { git.isKeptHere(desktop.path, RelativePath("Plan.md")) }
        resolve("Plan.md", ConflictChoice.BOTH)
        sync(desktop)

        assertEquals(
            listOf<Any?>(true, SECRET, emptyList<String>()),
            listOf(isTold, desktop.read("Plan (mine).md"), secrets())
        )
    }

    @Test
    fun `a list lost just before a move that shortens it still counts`() {
        laptop.write(".gitignore", "Private/\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", SECRET)
        runBlocking { git.commitAll(desktop.path, "before") }
        laptop.write(".gitignore", "Other/\n")
        sync(laptop)
        desktop.git("fetch", remote.path, "main:refs/heads/theirs")
        File(desktop, ".gitignore").delete()

        val isKept = Git.open(desktop).use {
            VaultMove(it).to(it.repository.resolve("refs/heads/theirs"))
            NeverShared(it).has("Private/Diary.md")
        }

        assertEquals(true, isKept)
    }

    @Test
    fun `nothing is asked about a folder a lost list kept out whose notes are all shared already`() {
        laptop.write("Private/Plan.md", "# Shared before the list")
        connect(laptop)
        laptop.write(".gitignore", "Private/\nDraft.md\n")
        laptop.write("Draft.md", SECRET)
        sync(laptop)
        File(laptop, ".gitignore").delete()

        sync(laptop)

        assertEquals(listOf("Draft.md"), runBlocking { git.keptHere(laptop.path) }.map { it.value })
    }

    @Test
    fun `nothing is asked about what is no longer in the vault`() {
        laptop.write(".gitignore", "Private/\n")
        laptop.write("Private/Diary.md", SECRET)
        connect(laptop)
        File(laptop, ".gitignore").delete()
        sync(laptop)
        val told = runBlocking { git.keptHere(laptop.path) }
        File(laptop, "Private").deleteRecursively()

        val after = runBlocking { git.keptHere(laptop.path) }

        assertEquals(1 to 0, told.size to after.size)
    }

    @Test
    fun `what the person chose to share stays private while another Notekea works in the vault`() {
        laptop.write(".gitignore", "Private/\n")
        laptop.write("Private/Diary.md", SECRET)
        connect(laptop)
        File(laptop, ".gitignore").delete()
        sync(laptop)
        val told = runBlocking { git.keptHere(laptop.path) }
        val exclude = laptop.read(".git/info/exclude")

        val unchanged = RandomAccessFile(File(laptop, ".git/notekea-lock"), "rw").use { file ->
            file.channel.lock().use {
                runBlocking { git.acknowledgeKeptHere(laptop.path, told, isShared = true) }
                laptop.read(".git/info/exclude") to runBlocking { git.keptHere(laptop.path) }
            }
        }

        assertEquals(exclude to told, unchanged)
    }

    @Test
    fun `what a list just brought kept out stays here when it is lost before the next commit`() {
        connect(laptop)
        connect(desktop)
        laptop.write(".gitignore", "Private/\n")
        sync(laptop)
        sync(desktop)
        desktop.write("Private/Diary.md", SECRET)
        File(desktop, ".gitignore").delete()

        repeat(2) { sync(desktop) }

        assertEquals(emptyList(), secrets())
    }

    @Test
    fun `what a list kept out stays here when the person's own Git brings a shorter one`() {
        laptop.write(".gitignore", "Private/\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", SECRET)
        laptop.write(".gitignore", "Other/\n")
        sync(laptop)

        desktop.git("pull", "--no-rebase", remote.path, "main")
        repeat(2) { sync(desktop) }

        assertEquals(emptyList(), secrets())
    }

    @Test
    fun `a repair keeps here what the list it takes back kept out`() {
        val shared = RepairChoice.entries.map { choice ->
            listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
            makeRemote()
            laptop.write("Plan.md", "# Before")
            laptop.write(".gitignore", "Other/\n")
            connect(laptop)
            connect(desktop)
            laptop.write("Plan.md", "# Theirs")
            laptop.write(".gitignore", "Other/\nPrivate/\n")
            sync(laptop)
            desktop.write("Plan.md", "# Mine")
            runBlocking { git.commitAll(desktop.path, "mine") }
            desktop.git("pull", "--no-rebase", remote.path, "main")
            desktop.write("Private/Diary.md", SECRET)

            runBlocking { git.repair(desktop.path, choice) }
            repeat(2) { sync(desktop) }
            secrets()
        }

        assertEquals(List(2) { emptyList() }, shared)
    }

    @Test
    fun `a list the person shortened before a repair keeps here what it covered`() {
        val shared = RepairChoice.entries.map { choice ->
            listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
            makeRemote()
            laptop.write("Plan.md", "# Before")
            laptop.write(".gitignore", "Private/\n")
            connect(laptop)
            connect(desktop)
            laptop.write("Plan.md", "# Theirs")
            laptop.write(".gitignore", "Other/\n")
            sync(laptop)
            desktop.write("Plan.md", "# Mine")
            runBlocking { git.commitAll(desktop.path, "mine") }
            desktop.git("pull", "--rebase", remote.path, "main")
            desktop.git("fetch", remote.path, "+main:refs/remotes/origin/main")
            desktop.write("Private/Diary.md", SECRET)
            desktop.write(".gitignore", "\n")

            runBlocking { git.repair(desktop.path, choice) }
            repeat(2) { sync(desktop) }
            secrets()
        }

        assertEquals(List(2) { emptyList() }, shared)
    }

    @Test
    fun `a list a stopped rebase brought, and the person shortened, keeps here what it covered`() {
        laptop.write("Plan.md", "# Before")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "# Theirs")
        laptop.write(".gitignore", "Private/\n")
        sync(laptop)
        desktop.write("Plan.md", "# Mine")
        runBlocking { git.commitAll(desktop.path, "mine") }
        desktop.git("pull", "--rebase", remote.path, "main")
        desktop.write("Private/Diary.md", SECRET)
        File(desktop, ".gitignore").delete()

        runBlocking {
            git.repair(desktop.path, RepairChoice.KEEP_MINE)
            git.commitAll(desktop.path, "after")
        }

        val isPrivate = runBlocking { git.keptHere(desktop.path) }.map { it.value }
        assertEquals(listOf("Private"), isPrivate)
    }

    @Test
    fun `a private note where a repair brings back one of its name goes beside it`() {
        laptop.write("Plan.md", "# Before")
        laptop.write("Draft.md", "# Shared before")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "# Theirs")
        File(laptop, "Draft.md").delete()
        laptop.write(".gitignore", "Draft.md\n")
        sync(laptop)
        desktop.write("Plan.md", "# Mine")
        runBlocking { git.commitAll(desktop.path, "mine") }
        desktop.git("pull", "--rebase", remote.path, "main")
        desktop.write("Draft.md", SECRET)

        runBlocking { git.repair(desktop.path, RepairChoice.KEEP_MINE) }
        repeat(2) { sync(desktop) }

        assertEquals(emptyList<String>() to SECRET, secrets() to desktop.read("Draft (conflict).md"))
    }

    @Test
    fun `a private name that ends in a space or holds a line break stays private, and hides no other`() {
        if (isWindows) return
        laptop.write(".gitignore", "Priv*\nza*\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Private /Diary.md", SECRET)
        desktop.write("za\nHome.md", SECRET)
        laptop.write(".gitignore", "Other/\n")
        sync(laptop)

        repeat(2) { sync(desktop) }
        desktop.write("Sub/Home.md", "# Home")
        sync(desktop)

        assertEquals(setOf(".gitignore", "Sub/Home.md"), shared().keys)
    }

    @Test
    fun `a gitignore of each side keeps out what either one did`() {
        laptop.write(".gitignore", "*.log\n")
        connect(laptop)
        desktop.write(".gitignore", "Private/\n")
        desktop.write("Private/Diary.md", SECRET)

        connect(desktop)
        val first = sync(desktop)
        laptop.write(".gitignore", "*.log\n*.tmp\n")
        sync(laptop)
        desktop.write(".gitignore", "Private/\n*.log\n*.bak\n")
        val second = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(
                emptyList<String>(),
                null,
                listOf(null, null),
                SECRET,
                "*.log\nPrivate/\n*.tmp\n*.bak\n",
                setOf(".gitignore")
            ),
            listOf(
                secrets(),
                first,
                second,
                desktop.read("Private/Diary.md"),
                shared()[".gitignore"],
                shared().keys
            )
        )
    }

    @Test
    fun `what another device stops ignoring stays here, and the person is told`() {
        laptop.write(".gitignore", "Private/\nDraft.md\n*.log\n")
        laptop.write("Home.md", "# Home")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", SECRET)
        desktop.write("Draft.md", SECRET)
        desktop.write("Trips/Draft.md", SECRET)
        desktop.write("Trips/Day.log", SECRET)

        laptop.write(".gitignore", "*.log\n")
        sync(laptop)
        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null)),
            listOf(secrets(), synced)
        )
    }

    @Test
    fun `a private note in conflict stays private when both are kept`() {
        meetPrivate("Draft.md")

        resolve("Draft.md", ConflictChoice.BOTH)
        val synced = sync(desktop)

        assertEquals(
            listOf<Any?>(emptyList<String>(), null, SECRET, "# Theirs"),
            listOf(secrets(), synced, desktop.read("Draft (mine).md"), desktop.read("Draft.md"))
        )
    }

    @Test
    fun `the next conflict of a note is shared, though the one before was private`() {
        meetPrivate("Draft.md")
        resolve("Draft.md", ConflictChoice.THEIRS)

        desktop.write("Draft.md", "# Mine now")
        laptop.write("Draft.md", "# Theirs again")
        sync(laptop)
        sync(desktop)

        val isToldAsPrivate = runBlocking { git.isKeptHere(desktop.path, RelativePath("Draft.md")) }
        assertEquals("# Mine now" to false, shared()["Draft (conflict).md"] to isToldAsPrivate)
    }

    @Test
    fun `a conflict is shared, though a private one of its name was deleted by hand`() {
        meetPrivate("Draft.md")
        File(desktop, "Draft (conflict).md").delete()
        laptop.write("Draft.md", "# Theirs again")
        sync(laptop)
        var isSaved = false

        val saving = Repository.getGlobalListenerList().addRefsChangedListener {
            if (it.repository.exactRef("refs/notekea/moving") == null || isSaved) return@addRefsChangedListener
            isSaved = true
            desktop.write("Draft.md", "# Saved meanwhile")
        }

        sync(desktop)
        saving.remove()
        sync(desktop)

        assertEquals("# Saved meanwhile", shared()["Draft (conflict).md"])
    }

    @Test
    fun `a note shared since is shared too when it is deleted and written again`() {
        meetPrivate("Draft.md")
        resolve("Draft.md", ConflictChoice.THEIRS)
        File(desktop, "Draft.md").delete()
        sync(desktop)

        desktop.write("Draft.md", "# Written again")
        sync(desktop)

        assertEquals("# Written again", shared()["Draft.md"])
    }

    @Test
    fun `a note written by hand under the name of a private copy already settled is shared`() {
        meetPrivate("Draft.md")
        resolve("Draft.md", ConflictChoice.THEIRS)

        desktop.write("Draft (conflict).md", "# By hand")
        sync(desktop)

        assertEquals("# By hand", shared()["Draft (conflict).md"])
    }

    // The remote brings a note where this computer has one its rules leave out.
    private fun meetPrivate(note: String) {
        laptop.write(".gitignore", "$note\n")
        connect(laptop)
        connect(desktop)
        desktop.write(note, SECRET)
        laptop.write(".gitignore", "\n")
        sync(laptop)
        laptop.write(note, "# Theirs")
        sync(laptop)
        sync(desktop)
    }

    @Test
    fun `a gitignore that lists what to sync shares neither the trash nor a note it leaves out`() {
        laptop.write(".gitignore", "*\n!*/\n!*.md\n!.gitignore\nDraft.md\n")
        laptop.write("Home.md", "# Home")
        laptop.write(".trash/Gone.md", SECRET)
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        laptop.write("Draft.md", "# Theirs")
        laptop.git("add", "-f", "Draft.md")
        sync(laptop)

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null), SECRET),
            listOf(secrets(), synced, desktop.read("Draft (conflict).md"))
        )
    }

    @Test
    fun `what another Git staged of the trash or over the limit is not shared`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        laptop.write(".trash/Gone.md", SECRET)
        RandomAccessFile(File(laptop, "Film.mp4"), "rw").use { it.setLength(FileLimits.MAX_SYNCED_BYTES + 1) }
        laptop.git("add", "-f", ".trash/Gone.md", "Film.mp4")
        laptop.write("New.md", "# New")

        val synced = sync(laptop)

        assertEquals(null to setOf("Home.md", "New.md"), synced to shared().keys)
    }

    @Test
    fun `a private note saved again while a sync writes the vault stays private`() {
        laptop.write(".gitignore", "Draft.md\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        laptop.write(".gitignore", "\n")
        laptop.write("Draft.md", "# Theirs")
        repeat(NOTES) { laptop.write("Aa/$it.md", "$it") }
        sync(laptop)
        val copy = File(desktop, "Draft (conflict).md")

        val program = thread {
            while (!copy.exists() && !File(desktop, "Aa/${NOTES - 1}.md").exists()) Thread.sleep(1)
            if (!File(desktop, "Draft.md").exists()) desktop.write("Draft.md", "$SECRET, saved again")
        }

        val synced = sync(desktop)
        program.join()
        sync(desktop)

        assertEquals(emptyList<String>() to null, secrets() to synced)
    }

    @Test
    fun `a private note whose name differs in capitals from one the remote brings stays private`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        connect(desktop)
        val isOneName = File(desktop, "HOME.md").exists()
        if (!isOneName) return
        desktop.write(".git/info/exclude", "Private.md\n")
        desktop.write("Private.md", SECRET)
        laptop.write("private.md", "# Theirs")
        sync(laptop)

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null), "# Theirs"),
            listOf(secrets(), synced, desktop.read("private.md"))
        )
    }

    @Test
    fun `text Git was told not to look at is neither shared nor lost`() {
        listOf("Skipped.md", "Assumed.md").forEach { laptop.write(it, "# One") }
        connect(laptop)
        connect(desktop)
        desktop.git("update-index", "--skip-worktree", "Skipped.md")
        desktop.git("update-index", "--assume-unchanged", "Assumed.md")
        listOf("Skipped.md", "Assumed.md").forEach { desktop.write(it, "$SECRET of $it") }
        listOf("Skipped.md", "Assumed.md").forEach { laptop.write(it, "# Two") }
        sync(laptop)

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null), "$SECRET of Skipped.md", "$SECRET of Assumed.md"),
            listOf(
                secrets(),
                synced,
                desktop.read("Skipped (conflict).md"),
                desktop.read("Assumed (conflict).md")
            )
        )
    }

    // Only the first of the two lists comes in: neither the old rules nor the new ones are whole.
    @Test
    fun `a sync let go between two lists of ignored files shares nothing either one keeps out`() {
        laptop.write(".gitignore", "Private/\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", SECRET)
        laptop.write(".gitignore", "")
        laptop.write("Private/.gitignore", "Diary.md\n")
        laptop.write("Alps.md/Inside.md", "# Alps")
        sync(laptop)

        var isBlocked = false
        val blocking = Repository.getGlobalListenerList().addRefsChangedListener {
            if (isBlocked || it.repository.exactRef("refs/notekea/moving") == null) return@addRefsChangedListener
            isBlocked = true
            desktop.write("Alps.md", "# In the way")
        }
        val stopped = sync(desktop) != null
        blocking.remove()
        repeat(2) { sync(desktop) }
        val meanwhile = secrets()
        File(desktop, "Alps.md").delete()
        repeat(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(true, true, emptyList<String>(), emptyList<String>(), SECRET),
            listOf(isBlocked, stopped, meanwhile, secrets(), desktop.read("Private/Diary.md"))
        )
    }

    // The disk fails while the new list is to enter. Only a list gone can fail, never the timing.
    @Test
    fun `the list of ignored files is never missing after a sync that fails`() {
        laptop.write(".gitignore", "Draft.md\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        val rules = File(desktop, ".gitignore")
        val fresh = File(desktop, ".git/notekea-moving/fresh")

        val missing = (1..ROUNDS).count { round ->
            laptop.write(".gitignore", "Draft.md\n# $round\n")
            sync(laptop)
            val isOver = AtomicBoolean(false)
            val failing = thread {
                while (!isOver.get() && rules.exists()) Thread.onSpinWait()
                if (!isOver.get()) fresh.delete()
            }
            sync(desktop)
            isOver.set(true)
            failing.join()
            val isMissing = !rules.exists()
            repeat(2) { sync(desktop) }
            isMissing
        }

        assertEquals(listOf<Any>(0, emptyList<String>()), listOf(missing, secrets()))
    }

    @Test
    fun `a sync killed once it wrote the new rules still keeps the note they left out`() {
        laptop.write(".gitignore", "Draft.md\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        laptop.write(".gitignore", "\n")
        sync(laptop)
        laptop.write("Draft.md", "# Theirs")
        sync(laptop)
        val left = File(root, "Killed")

        // The index is written once the files are, and before the branch.
        val killing = Repository.getGlobalListenerList().addIndexChangedListener {
            val isWritten = it.repository.directory.parentFile == desktop && desktop.read(".gitignore") == "\n"
            if (isWritten && !left.exists()) desktop.leaveAt(left)
        }

        sync(desktop)
        killing.remove()
        desktop.deleteRecursively()
        left.renameTo(desktop)
        File(desktop, ".git/index.lock").delete()
        File(desktop, "Draft (conflict).md").renameTo(File(desktop, "Draft.md"))

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null)),
            listOf(secrets(), synced)
        )
    }

    @Test
    fun `a private note of a connection that failed comes back under its own name`() {
        laptop.write("Draft.md", "# Theirs")
        connect(laptop)
        desktop.write(".gitignore", "Draft.md\n")
        desktop.write("Draft.md", SECRET)

        val failed = runBlocking { git.connect(desktop.path, url, null) { error("the settings cannot be kept") } }
        val again = connect(desktop)

        assertEquals(
            listOf<Any?>(true, Outcome.Success(Unit), emptyList<String>(), SECRET),
            listOf(failed is Outcome.Failure, again, secrets(), desktop.read("Draft (conflict).md"))
        )
    }

    private companion object {
        const val SECRET = "Only for this computer"
        const val NOTES = 1500
        const val ROUNDS = 40
    }
}
