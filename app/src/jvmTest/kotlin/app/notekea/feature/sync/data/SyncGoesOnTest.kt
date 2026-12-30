package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository

/** One file or one name that is in the way does not stop the rest, and what is cut short is finished. */
class SyncGoesOnTest : TwoComputers("notekea-goes-on") {
    private val hasPermissions = "posix" in FileSystems.getDefault().supportedFileAttributeViews()

    private fun connect(vault: File) = runBlocking { git.connect(vault.path, url, null) }

    private fun sync(vault: File) = runBlocking { SyncCycle.run(git, vault.path, null) }

    private fun File.texts(): List<String> = walkTopDown()
        .onEnter { it.name != ".git" }
        .filter { it.isFile }
        .map { it.readText() }
        .toList()

    private fun shared(): Map<String, String> = Git.open(remote).use { bare ->
        val repository = bare.repository
        val main = repository.resolve("refs/heads/main")
        GitTree.filesOf(repository, main).mapValues { repository.open(it.value.blob).bytes.decodeToString() }
    }

    @Test
    fun `two notes with the longest names there are, in conflict, are both kept and settled each with its own`() {
        val names = listOf("a", "b").map { "日".repeat(81) + "$it.md" }
        names.forEach { laptop.write(it, "# One") }
        connect(laptop)
        connect(desktop)
        names.forEach { laptop.write(it, "theirs") }
        sync(laptop)
        names.forEach { desktop.write(it, "mine of $it") }
        desktop.write("Later.md", "# Later")

        val synced = sync(desktop)
        val conflicts = runBlocking { git.conflicts(desktop.path) }.map { it.value }
        runBlocking { git.resolve(desktop.path, RelativePath(names.last()), ConflictChoice.MINE) }

        assertEquals(
            listOf<Any?>(null, names, "theirs", "mine of ${names.last()}", "# Later"),
            listOf(
                synced,
                conflicts,
                desktop.read(names.first()),
                desktop.read(names.last()),
                shared()["Later.md"]
            )
        )
    }

    @Test
    fun `a name too long for this disk is named, nothing is written, and what is here is still committed`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        connect(desktop)
        val long = "n".repeat(300) + ".md"
        shareUnwritten(long)
        desktop.write("Later.md", "# Later")

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(List(2) { SyncError.LongNames(listOf(long)) }, "# Later", listOf("Home.md", "Later.md")),
            listOf(
                synced,
                desktop.git("show", "HEAD:Later.md"),
                desktop
                    .list()
                    .orEmpty()
                    .filterNot { it == ".git" }
                    .sorted()
            )
        )
    }

    // As a computer whose disk takes it would.
    private fun shareUnwritten(name: String) {
        val blob = laptop.git("hash-object", "-w", "Home.md")
        laptop.git("update-index", "--add", "--cacheinfo", "100644,$blob,$name")
        laptop.git("commit", "-m", "long")
        laptop.git("push", remote.path, "main")
    }

    @Test
    fun `a change that cannot be brought does not stop what is written here from being committed`() {
        if (!hasPermissions) return
        laptop.write("Closed/Note.md", "# One")
        connect(laptop)
        connect(desktop)
        laptop.write("Closed/Note.md", "# Two")
        laptop.write("Closed/New.md", "# New")
        sync(laptop)
        val closed = File(desktop, "Closed").toPath()
        Files.setPosixFilePermissions(closed, PosixFilePermissions.fromString("r-xr-xr-x"))

        val stopped = List(2) { sync(desktop) != null }
        desktop.write("Later.md", "# Later")
        val committed = runBlocking { git.commitAll(desktop.path, "later") }
        val isIn = desktop.git("show", "HEAD:Later.md")
        Files.setPosixFilePermissions(closed, PosixFilePermissions.fromString("rwxr-xr-x"))
        val synced = sync(desktop)

        assertEquals(
            listOf<Any?>(listOf(true, true), Outcome.Success(Unit), "# Later", null, "# Two", "# Later"),
            listOf(stopped, committed, isIn, synced, desktop.read("Closed/Note.md"), shared()["Later.md"])
        )
    }

    @Test
    fun `notes left half brought back are asked about again, and can be deleted`() {
        if (!hasPermissions) return
        val lost = listOf("Trips/Lima.md", "Trips/Rome.md")
        lost.forEach { laptop.write(it, it) }
        connect(laptop)
        lost.forEach { File(laptop, it).delete() }
        val trips = File(laptop, "Trips").apply { mkdirs() }.toPath()
        Files.setPosixFilePermissions(trips, PosixFilePermissions.fromString("r-xr-xr-x"))
        val notes = lost.map(::RelativePath)

        val brought = runBlocking { git.settleGone(laptop.path, notes, GoneChoice.BRING_BACK) }
        val synced = sync(laptop)
        val deleted = runBlocking { git.settleGone(laptop.path, notes, GoneChoice.DELETE) }
        Files.setPosixFilePermissions(trips, PosixFilePermissions.fromString("rwxr-xr-x"))
        sync(laptop)

        assertEquals(
            listOf<Any?>(true, SyncError.NotesGone(notes), Outcome.Success(Unit), emptySet<String>()),
            listOf(brought is Outcome.Failure, synced, deleted, shared().keys)
        )
    }

    @Test
    fun `notes a cut sync had already deleted are not asked about, and it is finished`() {
        val synced = cutPull {}

        assertEquals(
            listOf<Any?>(null, setOf("Home.md", "Alps/In.md"), null),
            listOf(synced, shared().keys, desktop.read("One.md"))
        )
    }

    @Test
    fun `what is committed with another Git after a sync was cut stays`() {
        cutPull {
            desktop.write("Own.md", "# Own")
            desktop.git("add", "Own.md")
            desktop.git("commit", "-m", "own", "Own.md")
        }

        // Whose deletions the two notes are is no longer known.
        val gone = listOf("One.md", "Two.md").map(::RelativePath)
        runBlocking { git.settleGone(desktop.path, gone, GoneChoice.DELETE) }
        val synced = sync(desktop)

        assertEquals(
            listOf<Any?>(null, "# Own", setOf("Home.md", "Own.md", "Alps/In.md")),
            listOf(synced, desktop.read("Own.md"), shared().keys)
        )
    }

    // It deletes two notes, and is stopped by a file where it writes a folder.
    private fun cutPull(meanwhile: () -> Unit): SyncError? {
        listOf("One.md", "Two.md", "Home.md").forEach { laptop.write(it, it) }
        connect(laptop)
        connect(desktop)
        listOf("One.md", "Two.md").forEach { File(laptop, it).delete() }
        runBlocking { git.settleGone(laptop.path, listOf("One.md", "Two.md").map(::RelativePath), GoneChoice.DELETE) }
        laptop.write("Alps/In.md", "# In")
        sync(laptop)

        val blocking = Repository.getGlobalListenerList().addRefsChangedListener {
            val isMoving = it.repository.exactRef("refs/notekea/moving") != null
            if (isMoving && desktop.read("One.md") != null) desktop.write("Alps", "# In the way")
        }

        val stopped = runBlocking { git.pull(desktop.path, null) }
        blocking.remove()
        check(stopped is Outcome.Failure && !File(desktop, "One.md").exists())
        File(desktop, "Alps").delete()
        meanwhile()
        return sync(desktop)
    }

    @Test
    fun `keeping a version of mine that is gone by then leaves the note where it was`() {
        laptop.write("Plan.md", "# One")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "theirs")
        sync(laptop)
        desktop.write("Plan.md", "mine")
        sync(desktop)
        File(desktop, "Plan (conflict).md").delete()

        val settled = runBlocking { git.resolve(desktop.path, RelativePath("Plan.md"), ConflictChoice.MINE) }

        assertEquals(true to "theirs", (settled is Outcome.Failure) to desktop.read("Plan.md"))
    }

    @Test
    fun `notes that cannot be brought back can still be deleted`() {
        val lost = listOf("Trips/Lima.md", "Trips/Rome.md")
        lost.forEach { laptop.write(it, it) }
        laptop.write("Home.md", "# Home")
        connect(laptop)
        File(laptop, "Trips").deleteRecursively()
        laptop.write("Trips", "a file")
        sync(laptop)
        val notes = lost.map(::RelativePath)

        val brought = runBlocking { git.settleGone(laptop.path, notes, GoneChoice.BRING_BACK) }
        val deleted = runBlocking { git.settleGone(laptop.path, notes, GoneChoice.DELETE) }
        val synced = sync(laptop)

        assertEquals(
            listOf<Any?>(true, Outcome.Success(Unit), null, setOf("Home.md", "Trips")),
            listOf(brought is Outcome.Failure, deleted, synced, shared().keys)
        )
    }

    @Test
    fun `a file no program lets read stays as it was synced, and the rest goes on`() {
        if (!hasPermissions) return
        laptop.write("Report.docx", "a report")
        laptop.write("Home.md", "# Home")
        connect(laptop)
        listOf("Report.docx", "Locked.docx").forEach {
            if (it == "Locked.docx") laptop.write(it, "never read")
            Files.setPosixFilePermissions(File(laptop, it).toPath(), PosixFilePermissions.fromString("---------"))
        }
        laptop.write("New.md", "# New")

        val synced = sync(laptop)

        assertEquals(
            listOf<Any?>(null, mapOf("Report.docx" to "a report", "Home.md" to "# Home", "New.md" to "# New")),
            listOf(synced, shared())
        )
    }

    @Test
    fun `a note taken out that cannot be let go stops neither the commits nor the next syncs`() {
        if (!hasPermissions) return
        laptop.write("Plan.md", "# One")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "# Two")
        sync(laptop)
        val taken = File(desktop, ".git/notekea-moving/taken").apply { mkdirs() }.toPath()
        Files.createLink(taken.resolve("Plan.md"), File(desktop, "Plan.md").toPath())
        Files.setPosixFilePermissions(taken, PosixFilePermissions.fromString("r-xr-xr-x"))
        desktop.write("Later.md", "# Later")

        val synced = List(2) { sync(desktop) }
        Files.setPosixFilePermissions(taken, PosixFilePermissions.fromString("rwxr-xr-x"))

        assertEquals(
            listOf<Any?>(listOf(null, null), "# Two", setOf("Plan.md", "Later.md")),
            listOf(synced, desktop.read("Plan.md"), shared().keys)
        )
    }

    @Test
    fun `a note only the room holds is not deleted from the other devices, and is named`() {
        if (!hasPermissions) return
        laptop.write("Plan.md", "# One")
        connect(laptop)
        val taken = File(laptop, ".git/notekea-moving/taken").apply { mkdirs() }
        File(laptop, "Plan.md").renameTo(File(taken, "Plan.md"))
        Files.setPosixFilePermissions(taken.toPath(), PosixFilePermissions.fromString("r-xr-xr-x"))
        laptop.write("Later.md", "# Later")

        val synced = sync(laptop)
        val unread = runBlocking { git.unread(laptop.path) }.map { it.value }
        val meanwhile = shared().keys
        Files.setPosixFilePermissions(taken.toPath(), PosixFilePermissions.fromString("rwxr-xr-x"))
        sync(laptop)

        assertEquals(
            listOf<Any?>(null, listOf("Plan.md"), setOf("Plan.md", "Later.md"), "# One"),
            listOf(synced, unread, meanwhile, laptop.read("Plan.md"))
        )
    }

    @Test
    fun `a note taken out comes back beside when a file has the name of its folder`() {
        laptop.write("Trips/Lima.md", "# Lima")
        connect(laptop)
        laptop.write(".git/notekea-moving/taken/Trips/Lima.md", "# Lima, edited")
        File(laptop, "Trips").deleteRecursively()
        laptop.write("Trips", "a file")

        val synced = sync(laptop)

        assertEquals(listOf<Any?>(null, true), listOf(synced, "# Lima, edited" in laptop.texts()))
    }

    // Killed once it wrote their version of the note and not yet the earlier one of ours under its new name.
    @Test
    fun `a cut sync waits for another Git at work instead of being let go`() {
        laptop.write("Plan.md", "# Before")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "# Theirs")
        sync(laptop)
        desktop.write("Plan.md", "# Mine")
        runBlocking { git.commitAll(desktop.path, "mine") }
        val before = File(root, "Before").also { desktop.copyRecursively(it) }
        runBlocking { git.pull(desktop.path, null) }
        before.git("fetch", desktop.path, "main:refs/notekea/moving")
        desktop.deleteRecursively()
        before.renameTo(desktop)
        desktop.write("Plan.md", "# Theirs")
        val lock = File(desktop, ".git/index.lock").apply { writeText("") }

        val busy = sync(desktop)
        lock.delete()
        repeat(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(SyncError.Busy, listOf("# Mine", "# Theirs")),
            listOf(busy, desktop.texts().sorted())
        )
    }

    // The last instant before their version takes the place of LICENSE, whose copy sorts after it.
    @Test
    fun `the copy of a note is written before the note itself`() {
        val notes = listOf("LICENSE", "Plan.md")
        notes.forEach { laptop.write(it, "# Before") }
        connect(laptop)
        connect(desktop)
        notes.forEach { laptop.write(it, "# Theirs") }
        sync(laptop)
        notes.forEach { desktop.write(it, "# Mine of $it") }
        val isOver = AtomicBoolean(false)
        var seen: List<String>? = null
        val watching = thread {
            while (!isOver.get() && seen == null) {
                if (notes.any { desktop.read(it) == "# Theirs" }) seen = desktop.list().orEmpty().toList()
            }
        }

        sync(desktop)
        isOver.set(true)
        watching.join()

        assertEquals(true, seen?.containsAll(listOf("LICENSE (conflict)", "Plan (conflict).md")) ?: true, "$seen")
    }

    @Test
    fun `a version already replaced when a sync was killed does not come back as a conflict`() {
        laptop.write("Plan.md", "# Before")
        connect(laptop)
        laptop.write(".git/notekea-moving/taken/Plan.md", "# Before")
        laptop.write("Plan.md", "# After")

        sync(laptop)

        assertEquals(
            listOf("Plan.md" to "# After"),
            laptop
                .listFiles()
                .orEmpty()
                .filter { it.isFile }
                .map { it.name to it.readText() }
        )
    }

    @Test
    fun `a note a killed sync had taken out is back when the vault opens, and when it stops syncing`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)

        val found = listOf<suspend () -> Unit>(
            { git.takeBack(laptop.path, null) },
            { git.leave(laptop.path) }
        ).map { opening ->
            val room = File(laptop, ".git/notekea-moving/taken/Home.md").apply { parentFile.mkdirs() }
            Files.move(File(laptop, "Home.md").toPath(), room.toPath())
            runBlocking { opening() }
            laptop.read("Home.md")
        }

        assertEquals(listOf<String?>("# Home", "# Home"), found)
    }

    @Test
    fun `a note written again after a merge deleted it survives keeping mine`() {
        stopMerge()
        desktop.write("Gone.md", "written again")

        runBlocking { git.repair(desktop.path, RepairChoice.KEEP_MINE) }

        assertEquals("written again", desktop.read("Gone.md"))
    }

    @Test
    fun `a repair closed half way is asked again or finished, and no text is lost`() {
        val told = RepairChoice.entries.flatMap { choice -> INSTANTS.map { choice to it } }.mapNotNull { (choice, at) ->
            listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
            makeRemote()
            stopMerge()
            desktop.write("Home.md", "edited since")
            if (!killRepairAt(choice, at)) return@mapNotNull null
            repeat(2) {
                if (runBlocking { git.unfinished(desktop.path) } != null) {
                    runBlocking { git.repair(desktop.path, choice) }
                }
            }

            sync(desktop)
            val isKept = "edited since" in desktop.texts() && desktop.texts().any { "mine" in it }
            val chosen = if (choice == RepairChoice.KEEP_MINE) "edited since" else "# Home"
            val home = desktop.read("Home.md")
            listOf(choice, at, isKept, home).takeUnless { isKept && home == chosen }
        }

        assertEquals(emptyList(), told)
    }

    // Leaves the desktop as a kill at that instant of the repair would. False when the repair was over by then.
    private fun killRepairAt(choice: RepairChoice, instant: Int): Boolean {
        val left = File(root, "Killed").apply { deleteRecursively() }
        var count = 0

        fun pass(repository: Repository) {
            if (repository.directory.parentFile == desktop && ++count == instant) desktop.copyRecursively(left)
        }

        val events = Repository.getGlobalListenerList()
        val listeners = listOf(
            events.addIndexChangedListener { pass(it.repository) },
            events.addRefsChangedListener { pass(it.repository) }
        )

        runBlocking { git.repair(desktop.path, choice) }
        listeners.forEach { it.remove() }
        if (!left.exists()) return false
        desktop.deleteRecursively()
        left.renameTo(desktop)
        File(desktop, ".git/index.lock").delete()
        return true
    }

    // The person's own pull stops on Plan.md, once it deleted Gone.md.
    private fun stopMerge() {
        laptop.write("Plan.md", "# One")
        laptop.write("Gone.md", "# Gone")
        laptop.write("Home.md", "# Home")
        connect(laptop)
        connect(desktop)
        laptop.write("Plan.md", "theirs")
        File(laptop, "Gone.md").delete()
        sync(laptop)
        desktop.write("Plan.md", "mine")
        runBlocking { git.commitAll(desktop.path, "mine") }
        desktop.git("fetch", remote.path, "+refs/heads/main:refs/remotes/origin/main")
        val told = desktop.git("merge", "origin/main")
        check(runBlocking { git.unfinished(desktop.path) } != null) { told }
    }

    private companion object {
        val INSTANTS = 1..8
    }
}
