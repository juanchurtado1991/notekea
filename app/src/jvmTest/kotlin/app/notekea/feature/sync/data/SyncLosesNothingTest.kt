package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.FileLimits
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository

class SyncLosesNothingTest : TwoComputers("notekea-nothing-lost") {
    @Test
    fun `a synced file grown past the limit stays here, and the others keep the version that fitted`() {
        laptop.write("Film.mp4", SHORT)
        bothConnected()

        desktop.write("Later.md", "# Later")
        sync(desktop)
        laptop.grow("Film.mp4")
        val first = sync(laptop)
        val told = runBlocking { git.leftOut(laptop.path).also { git.acknowledgeLeftOut(laptop.path, it) } }

        desktop.write("Later.md", "# Later still")
        sync(desktop)
        val second = sync(laptop)

        assertEquals(
            listOf<Any?>(
                DONE,
                DONE,
                listOf(RelativePath("Film.mp4")),
                emptyList<RelativePath>(),
                GROWN,
                "# Later still",
                SHORT,
                SHORT,
                0
            ),
            listOf(
                first,
                second,
                told,
                runBlocking { git.leftOut(laptop.path) },
                File(laptop, "Film.mp4").length(),
                laptop.read("Later.md"),
                desktop.read("Film.mp4"),
                shared().read("Film.mp4"),
                runBlocking { git.pendingChanges(laptop.path) }
            )
        )
    }

    @Test
    fun `a file grown here and changed on another device is kept in both versions`() {
        laptop.write("Film.mp4", SHORT)
        bothConnected()
        desktop.write("Film.mp4", "Another cut.")
        sync(desktop)
        laptop.grow("Film.mp4")

        sync(laptop)

        assertEquals(
            listOf<Any?>("Another cut.", GROWN, "Another cut."),
            listOf(laptop.read("Film.mp4"), File(laptop, "Film (conflict).mp4").length(), shared().read("Film.mp4"))
        )
    }

    @Test
    fun `a file grown here stays here when another device deletes it, and is synced again once it fits`() {
        laptop.write("Film.mp4", SHORT)
        bothConnected()
        File(desktop, "Film.mp4").delete()
        sync(desktop)
        laptop.grow("Film.mp4")

        sync(laptop)
        val afterDeletion = File(laptop, "Film.mp4").length()
        laptop.write("Film.mp4", "Compressed.")
        sync(laptop)

        assertEquals(GROWN to "Compressed.", afterDeletion to shared().read("Film.mp4"))
    }

    @Test
    fun `a file that no longer fits and is then deleted here stays on the other devices`() {
        laptop.write("Film.mp4", SHORT)
        bothConnected()
        laptop.grow("Film.mp4")
        sync(laptop)
        File(laptop, "Film.mp4").delete()

        repeat(2) { sync(laptop) }

        assertEquals(listOf(SHORT, null), listOf(shared().read("Film.mp4"), laptop.read("Film.mp4")))
    }

    @Test
    fun `a pull keeps a file Git was told to ignore, beside the one the remote brings, and never shares it`() {
        laptop.write(".gitignore", "Draft.md\nPrivate/\n")
        bothConnected()
        desktop.write("Draft.md", "# Mine alone")
        desktop.write("Private/Diary.md", "# My diary")
        laptop.write(".gitignore", "")
        laptop.write("Draft.md", "# The shared draft")
        laptop.write("Private/Diary.md", "# Their diary")
        sync(laptop)

        repeat(2) { sync(desktop) }
        val shared = shared()

        assertEquals(
            listOf("# The shared draft", "# Mine alone", "# Their diary", "# My diary", null, null),
            listOf(
                desktop.read("Draft.md"),
                desktop.read("Draft (conflict).md"),
                desktop.read("Private/Diary.md"),
                desktop.read("Private/Diary (conflict).md"),
                shared.read("Draft (conflict).md"),
                shared.read("Private/Diary (conflict).md")
            )
        )
    }

    @Test
    fun `a first connection the disk stops half way and connected again leaves every note in the repository`() {
        if (!hasPermissions) return
        fillRemote()
        File(desktop, "Locked").mkdirs()

        val stopped = locked { connect(desktop) }
        val again = connect(desktop)

        assertEquals(
            listOf<Any?>(true, DONE, NOTES, NOTES),
            listOf(stopped is Outcome.Failure, again, desktop.notes(), shared().notes())
        )
    }

    @Test
    fun `a first connection killed before the notes are written and connected again leaves every note`() {
        fillRemote()
        val killed = File(root, "Killed")

        val listener = Repository.getGlobalListenerList().addRefsChangedListener {
            val refs = File(desktop, ".git/refs")
            val isMoving = File(refs, "heads/main").exists() || File(refs, "notekea/moving").exists()
            if (isMoving && !killed.exists()) desktop.copyRecursively(killed)
        }

        connect(desktop)
        listener.remove()
        val before = killed.notes()
        val again = connect(killed)

        assertEquals(
            listOf<Any?>(emptyMap<String, String>(), DONE, NOTES, NOTES),
            listOf(before, again, killed.notes(), shared().notes())
        )
    }

    @Test
    fun `a connection stopped half way and given up leaves the vault as it was, and none of the other's notes`() {
        if (!hasPermissions) return
        fillRemote()
        desktop.write("Plan.md", "# A plan of my own")
        desktop.write("Diary.md", "# Diary")
        File(desktop, "Locked").mkdirs()
        val before = desktop.notes()

        val stopped = locked { connect(desktop) }

        assertEquals(listOf<Any?>(true, before), listOf(stopped is Outcome.Failure, desktop.notes()))
    }

    @Test
    fun `a pull the disk stops half way is finished by the next sync, and deletes nothing elsewhere`() {
        if (!hasPermissions) return
        laptop.write("Home.md", "# Home")
        laptop.write("Locked/First.md", "# First")
        bothConnected()
        NOTES.forEach { (path, text) -> laptop.write(path, text) }
        sync(laptop)

        val stopped = locked { sync(desktop) }
        val again = sync(desktop)
        val all = NOTES + ("Home.md" to "# Home") + ("Locked/First.md" to "# First")

        assertEquals(
            listOf<Any?>(true, DONE, all, all),
            listOf(stopped is Outcome.Failure, again, desktop.notes(), shared().notes())
        )
    }

    @Test
    fun `settling a conflict leaves in the vault's trash the version not kept, with its last edits`() {
        laptop.write("A.md", "theirs")
        laptop.write("A (conflict).md", "mine")
        laptop.write("B.md", "theirs")
        laptop.write("B (conflict).md", "a note of my own")
        connect(laptop)
        laptop.write("A.md", "theirs, edited just now")

        runBlocking {
            git.resolve(laptop.path, RelativePath("A.md"), ConflictChoice.MINE)
            git.resolve(laptop.path, RelativePath("B.md"), ConflictChoice.THEIRS)
        }

        assertEquals(
            mapOf("A.md" to "theirs, edited just now", "B (conflict).md" to "a note of my own"),
            File(laptop, ".trash").notes()
        )
    }

    @Test
    fun `what another program is still writing in the version not kept reaches the trash`() {
        if (!hasPermissions) return
        laptop.write("A.md", "theirs")
        laptop.write("A (conflict).md", "mine")
        connect(laptop)
        val program = FileOutputStream(File(laptop, "A.md"), true).writer()

        runBlocking { git.resolve(laptop.path, RelativePath("A.md"), ConflictChoice.MINE) }
        program.use { it.write(", and more") }

        assertEquals("mine" to "theirs, and more", laptop.read("A.md") to laptop.read(".trash/A.md"))
    }

    @Test
    fun `a file no longer kept out leaves the lines the person wrote around it`() {
        connect(laptop)
        File(laptop, ".git/info/exclude").writeText("Secret.md\n/Draft.md\nPrivate.md\n")

        Git.open(laptop).use {
            JGitExclude.takeBack(it, "Draft.md")
            JGitExclude.add(it, listOf("Film.mp4"))
            JGitExclude.takeBack(it, "Film.mp4")
        }

        val kept = File(laptop, ".git/info/exclude").readLines().filter { it.isNotEmpty() }
        assertEquals(listOf("Secret.md", "Private.md"), kept)
    }

    @Test
    fun `a note put over another of one length and one instant, alone, is shared too`() {
        laptop.write(".gitignore", "Ignored.md")
        laptop.write("Bread.md", "- [x] buy bread")
        laptop.write("Ignored.md", "- [ ] buy Bread")
        val instant = System.currentTimeMillis() - AGO_MILLIS
        listOf("Bread.md", "Ignored.md").forEach { File(laptop, it).setLastModified(instant) }
        connect(laptop)

        File(laptop, "Bread.md").delete()
        File(laptop, "Ignored.md").renameTo(File(laptop, "Bread.md"))
        sync(laptop)

        assertEquals("- [ ] buy Bread", shared().read("Bread.md"))
    }

    @Test
    fun `a file no other device has, grown too large and then renamed, leaves its old name free`() {
        laptop.write("Home.md", "# Home")
        bothConnected()
        laptop.write("Box", "# Box")
        sync(laptop)
        desktop.write("Box/Film.mp4", SHORT)
        runBlocking { git.commitAll(desktop.path, "change") }
        desktop.grow("Box/Film.mp4")

        val clashing = sync(desktop)
        File(desktop, "Box").renameTo(File(desktop, "Films"))
        val renamed = sync(desktop)

        assertEquals(
            listOf(true, DONE, "# Box", GROWN),
            listOf(
                clashing is Outcome.Failure,
                renamed,
                desktop.read("Box"),
                File(desktop, "Films/Film.mp4").length()
            )
        )
    }

    @Test
    fun `an ignored file too large to share, set aside by a pull, is shared once it fits`() {
        laptop.write("Home.md", "# Home")
        bothConnected()
        laptop.grow("Film.mp4")
        sync(laptop)
        desktop.write("Film.mp4", "Another film.")
        sync(desktop)
        sync(laptop)

        laptop.write("Film (conflict).mp4", "Compressed.")
        sync(laptop)

        assertEquals(
            listOf("Another film.", "Compressed."),
            shared().let { listOf(it.read("Film.mp4"), it.read("Film (conflict).mp4")) }
        )
    }

    @Test
    fun `the list of what is kept out is replaced whole, never written over`() {
        laptop.write("Film.mp4", SHORT)
        connect(laptop)
        laptop.grow("Film.mp4")
        sync(laptop)
        val list = File(laptop, ".git/info/exclude")
        val asItWas = File(root, "exclude as it was")
        Files.createLink(asItWas.toPath(), list.toPath())
        val before = list.readText()

        laptop.write("Film.mp4", "Compressed.")
        sync(laptop)

        assertEquals(listOf(true, before), listOf("Film" !in list.readText(), asItWas.readText()))
    }

    @Test
    fun `a note deleted whose name is now an empty folder is deleted on the other devices`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Box", "# Box")
        bothConnected()
        File(laptop, "Box").delete()
        File(laptop, "Box").mkdirs()

        sync(laptop)
        sync(desktop)

        assertEquals(
            0 to mapOf("Home.md" to "# Home"),
            runBlocking { git.pendingChanges(laptop.path) } to desktop.notes()
        )
    }

    @Test
    fun `a branch's lock left by an app that was closed does not stop the sync for good`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        laptop.write("New.md", "# New")
        val locks = listOf("refs/heads/main.lock", "HEAD.lock", "config.lock").map { File(laptop, ".git/$it") }
        locks.forEach { it.writeText("") }

        val recent = sync(laptop)
        locks.forEach { it.setLastModified(0) }
        val old = sync(laptop)

        assertEquals(listOf(true, DONE), listOf(recent is Outcome.Failure, old))
    }

    @Test
    fun `a vault on a branch of its own beside one called as the remote's says so, and stays as it was`() {
        fillRemote()
        desktop.write("Draft.md", "# Draft")
        Git.init().setDirectory(desktop).setInitialBranch("main").call().use {
            it.add().addFilepattern(".").call()
            it
                .commit()
                .setMessage("mine")
                .setSign(false)
                .call()
            it
                .checkout()
                .setCreateBranch(true)
                .setName("draft")
                .call()
        }

        val connected = connect(desktop)
        val branch = Git.open(desktop).use { it.repository.branch }

        assertEquals(
            listOf<Any?>(SyncError.BranchTaken("draft", "main"), "draft", "# Draft", null),
            listOf(connected.errorOrNull(), branch, desktop.read("Draft.md"), desktop.read(NOTES.keys.first()))
        )
    }

    @Test
    fun `a vault whose Git is on no branch is not synced, and says why`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        Git.open(laptop).use { it.checkout().setName(it.repository.resolve("HEAD").name).call() }
        laptop.write("New.md", "# New")

        val outcomes = listOf(sync(laptop), connect(laptop))

        assertEquals(List(2) { SyncError.NoBranch }, outcomes.map { it.errorOrNull() })
    }

    private fun fillRemote() {
        NOTES.forEach { (path, text) -> laptop.write(path, text) }
        connect(laptop)
    }

    private fun bothConnected() = listOf(laptop, desktop).forEach { connect(it) }

    private fun connect(vault: File): Outcome<Unit, SyncError> = runBlocking { git.connect(vault.path, url, null) }

    private fun sync(vault: File): Outcome<Unit, SyncError> = runBlocking {
        val steps = listOf(
            git.commitAll(vault.path, "change"),
            git.pull(vault.path, null),
            git.push(vault.path, null)
        )

        steps.firstOrNull { it is Outcome.Failure } ?: DONE
    }

    private fun shared(): File = Files.createTempDirectory(root.toPath(), "shared").toFile().also { connect(it) }

    private val hasPermissions = "posix" in FileSystems.getDefault().supportedFileAttributeViews()

    private fun <T> locked(action: () -> T): T {
        val folder = File(desktop, "Locked").toPath()
        Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("r-xr-xr-x"))

        return try {
            action()
        } finally {
            Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwxr-xr-x"))
        }
    }

    // Sparse: it takes no room on the disk.
    private fun File.grow(path: String) = RandomAccessFile(File(this, path), "rw").use { it.setLength(GROWN) }

    private fun File.notes(): Map<String, String> = walkTopDown()
        .onEnter { it == this || !it.name.startsWith(".") }
        .filter { it.isFile }
        .associate { it.relativeTo(this).invariantSeparatorsPath to it.readText() }

    private companion object {
        const val AGO_MILLIS = 10_000
        const val SHORT = "A short cut."
        const val GROWN = FileLimits.MAX_SYNCED_BYTES + 1
        val DONE = Outcome.Success(Unit)

        val NOTES = mapOf(
            "Ideas/Boat.md" to "# Boat",
            "Locked/Secret.md" to "# Secret",
            "Plan.md" to "# Plan",
            "Zoo.md" to "# Zoo"
        )
    }
}
