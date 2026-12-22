package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Folders Notekea makes are named in lowercase (2026-12-14), and a vault's own folder of that name in another case
 * ("Journal") is the one used: a note is read and written in it, never in a second folder beside it.
 */
@OptIn(ExperimentalPathApi::class)
class VaultFilesTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)

    private val operations = OkioNoteFileOperations(
        FileSystem.SYSTEM,
        dispatchers
    )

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
    fun `a note in a vault's Journal is read and made there, asked for in lowercase`() = runTest(testDispatcher) {
        write("Journal/2026-12-13.md", "# Sat\n")
        write("Notekea/Memory.md", "## About me\n")

        val memory = store.read(
            vault.toString(),
            RelativePath("notekea/Memory.md")
        )

        operations.createFile(
            vault.toString(),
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

    private fun write(path: String, text: String) {
        val file: Path = vault.resolve(path)
        file.parent.createDirectories()
        file.writeText(text)
    }

    private companion object {
        const val TEMP_PREFIX = "notekea-vault-files"
    }
}
