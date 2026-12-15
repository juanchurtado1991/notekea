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
    private val dispatchers = FakeAppDispatchers(dispatcher = testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)

    private val operations = OkioNoteFileOperations(
        fileSystem = FileSystem.SYSTEM,
        dispatchers = dispatchers
    )

    private val store = OkioNoteContentStore(
        fileSystem = FileSystem.SYSTEM,
        dispatchers = dispatchers,
        attributes = NioNoteFileAttributes()
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `a note in a vault's Journal is read and made there, asked for in lowercase`() =
        runTest(context = testDispatcher) {
            write(path = "Journal/2026-12-13.md", text = "# Sat\n")
            write(path = "Notekea/Memory.md", text = "## About me\n")

            val memory = store.read(
                vaultPath = vault.toString(),
                path = RelativePath(value = "notekea/Memory.md")
            )

            operations.createFile(
                vaultPath = vault.toString(),
                path = RelativePath(value = "journal/2026-12-14.md")
            )

            assertEquals(
                expected = listOf<Any?>(
                    "## About me\n",
                    listOf("Journal", "Notekea"),
                    listOf("2026-12-13.md", "2026-12-14.md")
                ),
                actual = listOf(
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
        file.writeText(text = text)
    }

    private companion object {
        const val TEMP_PREFIX = "notekea-vault-files"
    }
}
