package app.notekea.core.notes.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.FileLimits
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.io.RandomAccessFile
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notes on real files: what the disk does and the in-memory file system does not. */
class NoteContentOnDiskTest : VaultOnDiskTestBase() {
    private val locks = NoteLocks()
    private val store = OkioNoteContentStore(
        FileSystem.SYSTEM,
        dispatchers,
        NioNoteFileAttributes(),
        locks
    )

    @Test
    fun `a note without read permission is there but unreadable, not gone`() = runTest(
        testDispatcher
    ) {
        // Windows has no POSIX permissions to take away.
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return@runTest

        val file = vault.resolve(NOTE.value).also { Files.writeString(it, TEXT) }

        Files.setPosixFilePermissions(file, emptySet())

        assertEquals(
            Outcome.Failure(NotesError.Unreadable(NOTE.value)),
            store.readText(vaultPath, NOTE)
        )
    }

    // The review of a conflict read both films whole.
    @Test
    fun `a file too large for a note is not read into memory`() = runTest(testDispatcher) {
        RandomAccessFile(vault.resolve(NOTE.value).toFile(), "rw").use { it.setLength(FileLimits.MAX_SYNCED_BYTES + 1) }

        assertEquals(Outcome.Failure(NotesError.Unreadable(NOTE.value)), store.readText(vaultPath, NOTE))
    }

    // "Keep mine" on a note deleted outside wrote it over the other one.
    @Test
    fun `a note that is gone is not taken for the one whose name differs in case`() = runTest(testDispatcher) {
        val other = RelativePath(NOTE.value.lowercase())
        store.write(vaultPath, other, TEXT)
        val tellsNoCase = Files.exists(vault.resolve(NOTE.value))
        if (tellsNoCase) return@runTest

        val read = store.readText(vaultPath, NOTE)
        store.write(vaultPath, NOTE, EDITED)

        assertEquals(
            listOf<Any?>(Outcome.Failure(NotesError.EntryMissing(NOTE.value)), TEXT, EDITED),
            listOf(read, store.read(vaultPath, other), store.read(vaultPath, NOTE))
        )
    }

    @Test
    fun `of many writers that read the same text at once, one writes and the others are told it changed`() =
        runBlocking {
            val onDisk = OkioNoteContentStore(FileSystem.SYSTEM, JvmAppDispatchers(), NioNoteFileAttributes(), locks)

            val written = List(ROUNDS) { round ->
                onDisk.write(vaultPath, NOTE, TEXT)

                List(WRITERS) { writer ->
                    async(Dispatchers.IO) { onDisk.replace(vaultPath, NOTE, TEXT, "$round $writer") }
                }.awaitAll().count { it is Outcome.Success }
            }

            assertEquals(List(ROUNDS) { 1 }, written)
        }

    @Test
    fun `a note with the longest name the disk takes can be saved`() = runTest(
        testDispatcher
    ) {
        val longest = RelativePath("a".repeat(n = 252) + ".md")
        Files.writeString(vault.resolve(longest.value), TEXT)

        val saved = store.write(vaultPath, longest, EDITED)

        assertEquals(
            Outcome.Success(value = Unit) to EDITED,
            saved to store.read(vaultPath, longest)
        )
    }

    @Test
    fun `a save keeps the permissions of the note it replaces, and a new note is written as usual`() =
        runTest(testDispatcher) {
            if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return@runTest

            val file = vault.resolve(NOTE.value).also { Files.writeString(it, TEXT) }

            val permissions = PosixFilePermissions.fromString("rw-r-----")
            Files.setPosixFilePermissions(file, permissions)
            val created = RelativePath("New.md")

            store.write(vaultPath, NOTE, EDITED)

            store.write(vaultPath, created, TEXT)

            assertEquals(
                permissions,
                Files.getPosixFilePermissions(file)
            )

            assertEquals(
                EDITED,
                Files.readString(file)
            )

            assertEquals(
                TEXT,
                Files.readString(vault.resolve(created.value))
            )
        }

    companion object {
        const val ROUNDS = 20
        const val WRITERS = 8
        private const val EDITED = "# Arepas\n\nEdited.\n"
        private const val TEXT = "# Arepas\n"
        private val NOTE = RelativePath("Arepas.md")
    }
}
