package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Notes on real files: what the disk does and the in-memory file system does not. */
@OptIn(ExperimentalPathApi::class)
class NoteContentOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)
    private val vaultPath = vault.toString()
    private val store = OkioNoteContentStore(
        FileSystem.SYSTEM,
        dispatchers,
        NioNoteFileAttributes()
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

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
        private const val EDITED = "# Arepas\n\nEdited.\n"
        private const val TEMP_PREFIX = "notekea-note-content"
        private const val TEXT = "# Arepas\n"
        private val NOTE = RelativePath("Arepas.md")
    }
}
