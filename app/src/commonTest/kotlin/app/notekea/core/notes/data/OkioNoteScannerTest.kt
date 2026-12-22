package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultListing
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class OkioNoteScannerTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fakeFileSystem = FakeFileSystem().apply { allowSymlinks = true }

    @Test
    fun `notes and folders are listed recursively with their size and date`() = runScannerTest {
        writeNote("Welcome.md")
        writeNote("Projects/Garden/Tomato plan.md")
        writeNote("Recipes/README.MD")

        assertEquals(
            Outcome.Success(
                VaultListing(
                    paths("Projects", "Projects/Garden", "Recipes"),
                    listOf(
                        "Projects/Garden/Tomato plan.md",
                        "Recipes/README.MD",
                        "Welcome.md"
                    ).map { expectedNoteFile(it) }
                )
            ),
            sortedFiles(scanner().scan(VAULT))
        )
    }

    @Test
    fun `hidden entries and links are skipped, other files listed apart, empty folders kept`() = runScannerTest {
        listOf(
            ".obsidian/app.md",
            ".trash/old.md",
            "Ideas/.draft.md",
            "attachments/shopping.txt"
        ).forEach { writeNote(it) }

        fakeFileSystem.createDirectories(vaultPath("Empty"))
        writeNote("Ideas/Reading list.md")

        fakeFileSystem.createSymlink(
            vaultPath("Ideas/loop"),
            VAULT.toPath()
        )

        fakeFileSystem.createSymlink(
            vaultPath("link.md"),
            vaultPath("Ideas/Reading list.md")
        )

        assertEquals(
            Outcome.Success(
                VaultListing(
                    paths("Empty", "Ideas", "attachments"),
                    listOf(expectedNoteFile("Ideas/Reading list.md")),
                    listOf(expectedNoteFile("attachments/shopping.txt"))
                )
            ),
            sortedFiles(scanner().scan(VAULT))
        )
    }

    @Test
    fun `a vault that is a symbolic link is followed`() = runScannerTest {
        writeNote("Welcome.md")

        fakeFileSystem.createSymlink(
            LINKED_VAULT.toPath(),
            VAULT.toPath()
        )

        assertEquals(
            Outcome.Success(
                VaultListing(
                    emptySet(),
                    listOf(expectedNoteFile("Welcome.md"))
                )
            ),
            scanner().scan(LINKED_VAULT)
        )
    }

    @Test
    fun `a missing vault, a file or a dangling link is missing and an unreadable vault is denied`() = runScannerTest {
        writeNote("Welcome.md")

        fakeFileSystem.createSymlink(
            LINKED_VAULT.toPath(),
            MISSING.toPath()
        )

        val file = "$VAULT/Welcome.md"

        assertEquals(
            listOf(MISSING, file, LINKED_VAULT).map {
                Outcome.Failure(NotesError.VaultMissing(it))
            },
            listOf(MISSING, file, LINKED_VAULT).map { scanner().scan(it) }
        )

        assertEquals(
            Outcome.Failure(NotesError.PermissionDenied(VAULT)),
            scanner(
                fileSystem = unlistable(VAULT.toPath())
            ).scan(VAULT)
        )
    }

    @Test
    fun `a subfolder that cannot be listed is shown empty`() = runScannerTest {
        writeNote("Welcome.md")
        writeNote("Private/secret.md")

        assertEquals(
            Outcome.Success(
                VaultListing(
                    paths("Private"),
                    listOf(expectedNoteFile("Welcome.md"))
                )
            ),
            scanner(
                fileSystem = unlistable(vaultPath("Private"))
            ).scan(VAULT)
        )
    }

    @Test
    fun `stat describes a visible note and nothing else`() = runScannerTest {
        listOf("Welcome.md", ".obsidian/app.md", "attachments/shopping.txt").forEach {
            writeNote(it)
        }

        fakeFileSystem.createDirectories(vaultPath("Folder.md"))

        assertEquals(
            listOf(expectedNoteFile("Welcome.md"), null, null, null, null),
            listOf(
                "Welcome.md",
                ".obsidian/app.md",
                "attachments/shopping.txt",
                "Folder.md",
                "Gone.md"
            ).map { scanner().stat(VAULT, RelativePath(it)) }
        )
    }

    @Test
    fun `statAttachment describes a visible file that is not a note and nothing else`() = runScannerTest {
        listOf("Welcome.md", ".obsidian/app.json", "attachments/plate.png").forEach {
            writeNote(it)
        }

        fakeFileSystem.createDirectories(vaultPath("Photos.png"))

        assertEquals(
            listOf(
                expectedNoteFile("attachments/plate.png"),
                null,
                null,
                null,
                null
            ),
            listOf(
                "attachments/plate.png",
                "Welcome.md",
                ".obsidian/app.json",
                "Photos.png",
                "Gone.png"
            ).map {
                scanner().statAttachment(VAULT, RelativePath(it))
            }
        )
    }

    private fun expectedNoteFile(path: String): NoteFile {
        val metadata = fakeFileSystem.metadata(vaultPath(path))

        return NoteFile(
            RelativePath(path),
            metadata.size,
            metadata.lastModifiedAtMillis?.let {
                Instant.fromEpochMilliseconds(it)
            }
        )
    }

    private fun paths(vararg values: String): Set<RelativePath> = values
        .map {
            RelativePath(it)
        }.toSet()

    private fun runScannerTest(block: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) { block() }

    private fun scanner(fileSystem: FileSystem = fakeFileSystem): OkioNoteScanner = OkioNoteScanner(
        fileSystem,
        FakeAppDispatchers(testDispatcher)
    )

    private fun sortedFiles(
        outcome: Outcome<VaultListing, NotesError>
    ): Outcome<VaultListing, NotesError> = outcome.map { listing ->
        listing.copy(files = listing.files.sortedBy { it.path.value })
    }

    private fun unlistable(folder: Path): FileSystem = object : ForwardingFileSystem(
        fakeFileSystem
    ) {
        override fun list(dir: Path): List<Path> = if (dir == folder) {
            throw IOException(DENIED)
        } else {
            super.list(dir)
        }

        override fun listOrNull(dir: Path): List<Path>? = if (dir == folder) {
            null
        } else {
            super.listOrNull(dir)
        }
    }

    private fun vaultPath(path: String): Path = VAULT.toPath() / path

    private fun writeNote(path: String) {
        val file = vaultPath(path)
        file.parent?.let { fakeFileSystem.createDirectories(it) }
        fakeFileSystem.write(file) { writeUtf8(CONTENT) }
    }

    companion object {
        private const val CONTENT = "# Note\n"
        private const val DENIED = "Permission denied"
        private const val LINKED_VAULT = "/home/ana/Linked"
        private const val MISSING = "/home/ana/Missing"
        private const val VAULT = "/home/ana/Notes"
    }
}
