package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.RepairChoice
import java.io.File
import java.io.FileOutputStream
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.attributes.FilterCommand
import org.eclipse.jgit.attributes.FilterCommandRegistry
import org.eclipse.jgit.lib.RepositoryState

class JGitRepairTest : TwoComputers("notekea-repair") {
    private fun leftHalfWay(
        isRebase: Boolean,
        beforeMoving: (Git) -> Unit = {},
        changeMore: () -> Unit = {}
    ) = runBlocking {
        laptop.write("Plan.md", "# Plan\n\nThe first draft.\n")

        laptop.write("Ideas.md", "# Ideas\n")

        git.connect(laptop.path, url, null)

        git.connect(desktop.path, url, null)

        laptop.write("Plan.md", "# Plan\n\nThe laptop's draft.\n")
        changeMore()

        git.commitAll(laptop.path, "laptop")

        git.push(laptop.path, null)

        desktop.write("Plan.md", "# Plan\n\nThe desktop's draft.\n")

        git.commitAll(desktop.path, "desktop")

        Git.open(desktop).use { opened ->
            opened.fetch().call()
            beforeMoving(opened)
            val theirs = opened.repository.resolve("refs/remotes/origin/main")

            if (isRebase) {
                opened.rebase().setUpstream(theirs).call()
            } else {
                opened.merge().include(theirs).call()
            }
        }

        desktop.write("Ideas.md", "# Ideas\n\nWritten after the crash.\n")
    }

    @Test
    fun `a vault left in the middle of a merge is told, with the notes changed here, and nothing else is`() =
        runBlocking {
            leftHalfWay(false)

            assertEquals(
                listOf<Any?>(
                    RepositoryState.MERGING,
                    listOf("Ideas.md", "Plan.md"),
                    null,
                    true
                ),
                listOf<Any?>(
                    desktop.state(),
                    git
                        .unfinished(desktop.path)
                        ?.changedHere
                        ?.map { it.value },
                    git.unfinished(laptop.path),
                    "<<<<<<<" in desktop.read("Plan.md").orEmpty()
                )
            )
        }

    @Test
    fun `keeping mine undoes the merge, keeps what was written since, and the next sync keeps both sides`() =
        runBlocking {
            leftHalfWay(false)

            git.repair(desktop.path, RepairChoice.KEEP_MINE)

            val repaired = listOf(desktop.state(), desktop.read("Plan.md"), desktop.read("Ideas.md"))

            git.commitAll(desktop.path, "after the repair")

            git.pull(desktop.path, null)

            assertEquals(
                listOf<Any?>(
                    RepositoryState.SAFE,
                    "# Plan\n\nThe desktop's draft.\n",
                    "# Ideas\n\nWritten after the crash.\n",
                    "# Plan\n\nThe laptop's draft.\n",
                    "# Plan\n\nThe desktop's draft.\n",
                    null
                ),
                repaired + listOf(
                    desktop.read("Plan.md"),
                    desktop.read("Plan (conflict).md"),
                    git.unfinished(desktop.path)
                )
            )
        }

    @Test
    fun `keeping mine copies a clashing note, as the person left it, to the vault's trash`() = runBlocking {
        leftHalfWay(false)

        desktop.write("Plan.md", HAND_MERGED)

        git.repair(desktop.path, RepairChoice.KEEP_MINE)

        assertEquals(
            "# Plan\n\nThe desktop's draft.\n" to HAND_MERGED,
            desktop.read(path = "Plan.md") to desktop.read(".trash/Sync repair/Plan.md")
        )
    }

    @Test
    fun `a rebase cut short is repaired the same way`() = runBlocking {
        leftHalfWay(true)
        val before = desktop.state().isRebasing

        git.repair(desktop.path, RepairChoice.KEEP_MINE)

        assertEquals(
            listOf<Any?>(
                true,
                RepositoryState.SAFE,
                "# Plan\n\nThe desktop's draft.\n",
                "# Ideas\n\nWritten after the crash.\n"
            ),
            listOf<Any?>(
                before,
                desktop.state(),
                desktop.read("Plan.md"),
                desktop.read("Ideas.md")
            )
        )
    }

    @Test
    fun `going back to the remote takes its notes, and what was changed here is in the vault's trash`() = runBlocking {
        leftHalfWay(false)

        git.repair(desktop.path, RepairChoice.TAKE_REMOTE)

        val kept = File(desktop, ".trash")
            .walkTopDown()
            .filter { it.isFile }
            .associate {
                it.name to it.readText()
            }

        assertEquals(
            listOf<Any?>(
                RepositoryState.SAFE,
                "# Plan\n\nThe laptop's draft.\n",
                "# Ideas\n",
                "# Ideas\n\nWritten after the crash.\n",
                true,
                0
            ),
            listOf<Any?>(
                desktop.state(),
                desktop.read("Plan.md"),
                desktop.read("Ideas.md"),
                kept["Ideas.md"],
                "Plan.md" in kept,
                git.pendingChanges(desktop.path)
            )
        )
    }

    @Test
    fun `a vault that is in the middle of nothing is left as it is by a repair`() = runBlocking {
        laptop.write("Plan.md", "# Plan\n")

        git.connect(laptop.path, url, null)

        laptop.write("Plan.md", "# Plan\n\nNot committed yet.\n")

        git.repair(laptop.path, RepairChoice.TAKE_REMOTE)

        assertEquals(
            "# Plan\n\nNot committed yet.\n" to false,
            laptop.read(path = "Plan.md") to File(laptop, ".trash").exists()
        )
    }

    @Test
    fun `a repair the disk stops half way leaves what was written since in the vault or its trash`() = runBlocking {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return@runBlocking

        laptop.write("Locked/Note.md", "# Note\n")
        leftHalfWay(false) { laptop.write("Locked/Theirs.md", "# To be taken back\n") }
        desktop.write("Locked/Note.md", "# Note\n\nWritten after the crash.\n")
        val locked = File(desktop, "Locked").toPath()
        Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("r-xr-xr-x"))

        val repaired = git.repair(desktop.path, RepairChoice.KEEP_MINE)
        Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("rwxr-xr-x"))

        val texts = desktop
            .walkTopDown()
            .onEnter { it.name != ".git" }
            .filter { it.isFile }
            .map { it.readText() }
            .toSet()

        assertEquals(
            listOf(true, true, true),
            listOf(
                repaired is Outcome.Failure,
                "# Ideas\n\nWritten after the crash.\n" in texts,
                "# Note\n\nWritten after the crash.\n" in texts
            )
        )
    }

    @Test
    fun `a repair that ends leaves in the trash only the notes that clashed`() = runBlocking {
        leftHalfWay(false)

        git.repair(desktop.path, RepairChoice.KEEP_MINE)

        val trashed = File(desktop, ".trash")
            .walkTopDown()
            .filter { it.isFile }
            .map { it.name }
            .toList()

        assertEquals(listOf("Plan.md"), trashed)
    }

    @Test
    fun `what the person staged since is kept by both repairs, and what the merge wrote is in the trash`() =
        runBlocking {
            val kept = RepairChoice.entries.map { choice ->
                listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
                makeRemote()
                laptop.write("Theirs.md", "# Before\n")
                leftHalfWay(false) { laptop.write("Theirs.md", "# Changed by the laptop\n") }
                desktop.write("Plan.md", HAND_MERGED)
                desktop.write("New.md", "# Written during the merge\n")
                Git.open(desktop).use { it.add().addFilepattern(".").call() }

                git.repair(desktop.path, choice)

                val trash = File(desktop, ".trash").walkTopDown().filter { it.isFile }.associate {
                    it.name to
                        it.readText()
                }
                listOf(desktop.read("New.md") ?: trash["New.md"], trash["Plan.md"], trash["Theirs.md"])
            }

            assertEquals(
                List(2) { listOf("# Written during the merge\n", HAND_MERGED, "# Changed by the laptop\n") },
                kept
            )
        }

    @Test
    fun `a note another program saves while a repair writes it stays`() = runBlocking {
        val kept = listOf(false, true).flatMap { isRebase -> RepairChoice.entries.map { isRebase to it } }.map {
            listOf(laptop, desktop, remote).forEach { folder -> folder.deleteRecursively() }
            makeRemote()
            laptop.write("Theirs.md", "# Before\n")
            leftHalfWay(it.first) { laptop.write("Theirs.md", "# Changed by the laptop\n") }

            onceWriting("Theirs.md") { desktop.write("Theirs.md", SAVED) }
            git.repair(desktop.path, it.second)

            desktop.walkTopDown().onEnter { folder -> folder.name != ".git" }.count { file ->
                file.isFile && file.readText() == SAVED
            }
        }

        assertEquals(List(4) { 1 }, kept)
    }

    @Test
    fun `what another program is still writing in a note that clashed goes to the trash with it`() = runBlocking {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return@runBlocking
        leftHalfWay(false)
        desktop.write("Plan.md", HAND_MERGED)
        val program = FileOutputStream(File(desktop, "Plan.md"), true).writer()

        git.repair(desktop.path, RepairChoice.KEEP_MINE)
        program.use { it.write("And more.\n") }

        assertEquals(HAND_MERGED + "And more.\n", desktop.read(".trash/Sync repair/Plan.md"))
    }

    @Test
    fun `what Git set aside to start a rebase comes back with either repair`() = runBlocking {
        val kept = RepairChoice.entries.map { choice ->
            listOf(laptop, desktop, remote).forEach { it.deleteRecursively() }
            makeRemote()
            laptop.write("Diary.md", "# Diary\n")
            leftHalfWay(true, { opened ->
                opened.repository.config.setBoolean("rebase", null, "autostash", true)
                desktop.write("Diary.md", SAVED)
            })

            git.repair(desktop.path, choice)
            listOf(desktop.read("Diary.md"), desktop.read(".trash/Sync repair/Diary.md"), desktop.state())
        }

        assertEquals(
            listOf(listOf(SAVED, null, RepositoryState.SAFE), listOf("# Diary\n", SAVED, RepositoryState.SAFE)),
            kept
        )
    }

    // Git asks the filter for the text of the note once it has read the vault, just before it writes the note.
    private fun onceWriting(note: String, action: () -> Unit) {
        FilterCommandRegistry.register(FILTER) { _, input, output ->
            object : FilterCommand(input, output) {
                override fun run(): Int {
                    action()
                    input.copyTo(output)
                    output.close()
                    input.close()
                    return -1
                }
            }
        }

        desktop.write(".git/info/attributes", "$note filter=meanwhile\n")

        Git.open(desktop).use {
            it.repository.config.setString("filter", "meanwhile", "smudge", FILTER)
            it.repository.config.save()
        }
    }

    private companion object {
        const val SAVED = "# Saved by another program\n"
        const val FILTER = "jgit://builtin/notekea-test/smudge"
        const val HAND_MERGED = "# Plan\n\nThe laptop's draft and the desktop's, joined by hand.\n"
    }
}
