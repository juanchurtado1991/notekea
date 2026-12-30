package app.notekea.feature.sync.data

import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git

/** The person's own Git stopped half way: a repair loses none of what they wrote, or touches nothing and says so. */
class RepairAfterOwnGitTest : TwoComputers("notekea-own-git") {
    private fun sync(vault: File) = runBlocking { SyncCycle.run(git, vault.path, null) }

    private fun commit() = runBlocking { git.commitAll(desktop.path, "mine") }.errorOrNull()

    private fun repair(choice: RepairChoice) = runBlocking { git.repair(desktop.path, choice) }.errorOrNull()

    private fun File.texts(): Map<String, String> = walkTopDown()
        .onEnter { it.name != ".git" }
        .filter { it.isFile }
        .associate { it.relativeTo(this).invariantSeparatorsPath to it.readText() }

    private fun startAgain() {
        listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
        makeRemote()
        listOf("Alps.md", "Bern.md", "Cork.md").forEach { laptop.write(it, "# Before") }
        runBlocking { listOf(laptop, desktop).forEach { git.connect(it.path, url, null) } }
    }

    private fun changeThere(vararg notes: String) {
        notes.forEach { laptop.write(it, "# Theirs") }
        sync(laptop)
    }

    @Test
    fun `what Git set aside to start a merge comes back with either repair`() {
        val kept = RepairChoice.entries.map { choice ->
            startAgain()
            changeThere("Bern.md")
            desktop.write("Bern.md", "# Mine")
            commit()
            desktop.write("Alps.md", "# Not committed")
            desktop.git("pull", "--no-rebase", "--autostash", remote.path, "main")
            val isAside = desktop.read("Alps.md") == "# Before"

            repair(choice)

            listOf(isAside, "# Not committed" in desktop.texts().values, sync(desktop), desktop.state().name)
        }

        assertEquals(List(2) { listOf(true, true, null, "SAFE") }, kept)
    }

    @Test
    fun `a clash settled by hand earlier in a rebase is kept by either repair`() {
        val kept = RepairChoice.entries.map { choice ->
            startAgain()
            changeThere("Alps.md", "Bern.md")
            listOf("Alps.md", "Bern.md", "Cork.md").forEach {
                desktop.write(it, "# Mine")
                commit()
            }
            desktop.git("pull", "--rebase", remote.path, "main")
            desktop.write("Alps.md", "# Settled by hand")
            desktop.git("add", "Alps.md")
            desktop.git("rebase", "--continue")
            val isStopped = "<<<<<<<" in desktop.read("Bern.md").orEmpty()

            repair(choice)

            listOf(isStopped, "# Settled by hand" in desktop.texts().values, desktop.state().name)
        }

        assertEquals(List(2) { listOf(true, true, "SAFE") }, kept)
    }

    @Test
    fun `a version the rebase had not come to is in the trash when the note was written meanwhile`() {
        startAgain()
        changeThere("Bern.md")

        listOf("# Mine", "# Mine, later").forEach {
            desktop.write("Bern.md", it)
            commit()
        }

        desktop.git("pull", "--rebase", remote.path, "main")
        desktop.write("Bern.md", "# Settled by hand")
        desktop.git("add", "Bern.md")
        desktop.write("Bern.md", "# Written meanwhile")

        repair(RepairChoice.KEEP_MINE)

        val texts = desktop.texts().filterKeys { it != ".gitignore" }
        val trashed = texts.filterKeys { it.startsWith(".trash/") }.values.toSet()
        assertEquals("# Written meanwhile" to setOf("# Mine, later"), texts["Bern.md"] to trashed)
    }

    @Test
    fun `a repair killed half way leaves the version with marks in the trash, whoever ends the merge`() {
        val marked = listOf(false, true).map { isEndedByHand ->
            startAgain()
            changeThere("Bern.md")
            stopMerge()
            Git.open(desktop).use { MoveRoom(it, isReplacing = true).take("Bern.md") }
            desktop.write("Bern.md", "# Written since")
            if (isEndedByHand) desktop.git("commit", "-a", "-m", "by hand") else repair(RepairChoice.KEEP_MINE)
            commit()

            val (trashed, there) = desktop.texts().entries.partition { it.key.startsWith(".trash/") }
            listOf(trashed, there).map { files -> files.count { "<<<<<<<" in it.value } }
        }

        assertEquals(List(2) { listOf(1, 0) }, marked)
    }

    @Test
    fun `going back to the repository, cut short, discards no merge the person ended by hand since`() {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return
        startAgain()
        changeThere("Bern.md")
        stopMerge()

        // A disk that refuses the repair, as a kill in the middle would.
        Files.setPosixFilePermissions(desktop.toPath(), PosixFilePermissions.fromString("r-xr-xr-x"))
        repair(RepairChoice.TAKE_REMOTE)
        Files.setPosixFilePermissions(desktop.toPath(), PosixFilePermissions.fromString("rwxr-xr-x"))

        desktop.write("Bern.md", "# Settled by hand")
        desktop.git("commit", "-a", "-m", "by hand")
        sync(desktop)

        assertEquals("# Settled by hand", desktop.read("Bern.md"))
    }

    @Test
    fun `going back to the repository, killed half way, puts in the trash also what was committed here alone`() {
        startAgain()
        changeThere("Bern.md")
        desktop.write("Alps.md", "# Mine, not sent")
        commit()

        Git.open(desktop).use {
            it.repository.config.setString("notekea-repairing", null, "trash", ".trash/Sync repair")
            it.repository.config.save()
            MoveRoom(it, isReplacing = true).take("Alps.md")
        }

        runBlocking { git.takeBack(desktop.path, null) }

        val trashed = desktop
            .texts()
            .filterKeys { it.startsWith(".trash/") }
            .values
            .toList()
        assertEquals("# Before" to listOf("# Mine, not sent"), desktop.read("Alps.md") to trashed)
    }

    @Test
    fun `what Notekea does not know how to finish is left as it is, and said`() {
        val left = mapOf<String, () -> Unit>(
            "bisect" to { desktop.git("bisect", "start") },
            "a note Git is told not to look at" to {
                desktop.git("update-index", "--assume-unchanged", "Cork.md")
                desktop.write("Cork.md", "# Only here")
                stopMerge()
            },
            "several commits picked" to {
                desktop.write("Bern.md", "# Mine")
                commit()
                desktop.git("fetch", remote.path, "main")
                desktop.git("cherry-pick", "FETCH_HEAD~1", "FETCH_HEAD")
            },
            "a merge whose stash is gone" to {
                stopMerge()
                desktop.write(".git/MERGE_AUTOSTASH", "1".repeat(40))
            },
            "a stash that clashed" to {
                desktop.write("Bern.md", "# Stashed")
                desktop.git("stash")
                desktop.write("Bern.md", "# Mine")
                commit()
                desktop.git("stash", "pop")
            }
        )

        val told = left.mapValues { (_, leave) ->
            startAgain()
            changeThere("Alps.md")
            changeThere("Bern.md")
            leave()
            val before = desktop.texts()
            val stopped = commit()
            val repaired = RepairChoice.entries.map { repair(it) }
            listOf(stopped, repaired, runBlocking { git.unfinished(desktop.path) }, before == desktop.texts())
        }

        val refused = SyncError.LeftByGit
        assertEquals(left.mapValues { listOf(refused, listOf(refused, refused), null, true) }, told)
    }

    @Test
    fun `a vault that is a linked copy of another repository is left as it is, and said`() {
        startAgain()
        val linked = File(root, "Linked")
        desktop.git("worktree", "add", linked.path)
        linked.write("Alps.md", "# Mine")
        val before = linked.texts()

        val told = listOf(
            runBlocking { git.connect(linked.path, url, null) }.errorOrNull(),
            runBlocking { git.commitAll(linked.path, "a commit") }.errorOrNull()
        )

        assertEquals(List(2) { SyncError.LinkedCopy } to before, told to linked.texts())
    }

    private fun stopMerge() {
        desktop.write("Bern.md", "# Mine")
        commit()
        desktop.git("pull", "--no-rebase", remote.path, "main")
    }
}
