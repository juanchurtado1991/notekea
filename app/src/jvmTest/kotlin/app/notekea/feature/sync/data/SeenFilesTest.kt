package app.notekea.feature.sync.data

import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git

class SeenFilesTest : TwoComputers("notekea-seen") {
    private val note get() = File(laptop, NOTE)

    @Test
    fun `a file is read once, and again when anything in it may have changed`() {
        laptop.write(NOTE, "# One")
        runBlocking { git.connect(laptop.path, url, null) }

        val changes = listOf<Pair<String, () -> Unit>>(
            "written over with its time put back" to {
                val time = Files.getLastModifiedTime(note.toPath())
                RandomAccessFile(note, "rw").use { it.write("# Two".toByteArray()) }
                Files.setLastModifiedTime(note.toPath(), time)
            },
            "another file moved there" to { replaceWith("# Six") },
            "a copy with its time" to {
                val time = Files.getLastModifiedTime(note.toPath())
                laptop.write("Other", "# Ten")
                Files.setLastModifiedTime(File(laptop, "Other").toPath(), time)
                Files.copy(
                    File(laptop, "Other").toPath(),
                    note.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.COPY_ATTRIBUTES
                )
                File(laptop, "Other").delete()
            }
        )

        val told = changes.map { (name, change) ->
            seeOnce()
            change()
            val found = Git.open(laptop).use { VaultFiles.statusOf(it).modified }
            runBlocking { git.commitAll(laptop.path, name) }
            name to found
        }

        assertEquals(changes.map { it.first to setOf(NOTE) }, told)
    }

    @Test
    fun `a file changed in the instant of the reading is not taken as read`() {
        laptop.write(NOTE, "# One")
        runBlocking { git.connect(laptop.path, url, null) }
        seeOnce()

        val seen = SeenFiles(File(laptop, ".git"))
        replaceWith("# Six")
        val identity = FileIdentity.of(note)!!
        seen.remember(NOTE, identity, READING, Git.open(laptop).use { it.repository.resolve("HEAD") })
        seen.save()

        assertEquals(null, SeenFiles(File(laptop, ".git")).blobOf(NOTE, identity, READING))
    }

    // The note is older than the reading and known without reading it: the system's own clock has to move for both.
    private fun seeOnce() {
        val isSeen = generateSequence {
            Git.open(laptop).use { VaultFiles.statusOf(it) }
            Thread.sleep(TICK)
            SeenFiles(File(laptop, ".git")).blobOf(NOTE, FileIdentity.of(note)!!, READING) != null
        }.take(TRIES).any { it }

        check(isSeen) { "This system does not tell when a file changed" }
    }

    private fun replaceWith(text: String) {
        val time = Files.getLastModifiedTime(note.toPath())
        laptop.write("Other", text)
        Files.setLastModifiedTime(File(laptop, "Other").toPath(), time)
        Files.move(File(laptop, "Other").toPath(), note.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private companion object {
        const val NOTE = "Plan.md"
        const val READING = "DIRECT"
        const val TICK = 20L
        const val TRIES = 100
    }
}
