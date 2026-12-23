package app.notekea.core.notes.data

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Folders Notekea makes are named in lowercase, and a vault's own folder of that name in another case ("Journal") is
 * the one used: a note is read and written in it, never in a second folder beside it.
 */
class VaultFilesTest : VaultOnDiskTestBase() {
    private val locks = NoteLocks()
    private val operations = OkioNoteFileOperations(
        FileSystem.SYSTEM,
        dispatchers,
        locks
    )

    private val store = OkioNoteContentStore(
        FileSystem.SYSTEM,
        dispatchers,
        NioNoteFileAttributes(),
        locks
    )

    @Test
    fun `a note in a vault's Journal is read and made there, asked for in lowercase`() = runTest(testDispatcher) {
        write("Journal/2026-12-13.md", "# Sat\n")
        write("Notekea/Memory.md", "## About me\n")

        val memory = store.read(
            vaultPath,
            RelativePath("notekea/Memory.md")
        )

        operations.createFile(
            vaultPath,
            RelativePath("journal/2026-12-14.md")
        )

        assertEquals(
            listOf<Any?>(
                "## About me\n",
                listOf("Journal", "Notekea"),
                listOf("2026-12-13.md", "2026-12-14.md")
            ),
            listOf(
                memory,
                vault.listDirectoryEntries().map { it.name }.sorted(),
                vault
                    .resolve("Journal")
                    .listDirectoryEntries()
                    .map { it.name }
                    .sorted()
            )
        )
    }

    @Test
    fun `a note is found whichever way its accents are written, and not made twice`() = runTest(testDispatcher) {
        write("Cafe\u0301.md", "Black.\n")

        val read = store.read(vaultPath, RelativePath("Caf\u00E9.md"))
        val made = operations.createFile(vaultPath, RelativePath("Caf\u00E9.md"))

        assertEquals(
            listOf<Any?>("Black.\n", Outcome.Failure(NotesError.NameTaken("Caf\u00E9.md")), 1),
            listOf(read, made, vault.listDirectoryEntries().size)
        )
    }

    private fun write(path: String, text: String) {
        val file: Path = vault.resolve(path)
        file.parent.createDirectories()
        file.writeText(text)
    }
}
