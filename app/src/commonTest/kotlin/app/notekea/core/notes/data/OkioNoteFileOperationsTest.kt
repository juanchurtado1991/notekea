package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.NotesError
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.Sink
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class OkioNoteFileOperationsTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fakeFileSystem = FakeFileSystem().apply {
        createDirectories(
            VAULT.toPath() / IDEAS
        )
    }

    // Audit: a path with `..` wrote outside the vault, Okio taking `\\` for a separator as well.
    @Test
    fun `nothing is created or moved out of the vault`() = runTest(testDispatcher) {
        val note = path("$IDEAS/Note.md")

        operations().createFile(VAULT, note)

        val outcomes = listOf(
            operations().createFile(VAULT, path("..\\..\\evil.md")),
            operations().createFile(VAULT, path("../evil.md")),
            operations().createFolder(VAULT, path("$IDEAS/../../evil")),
            operations().move(VAULT, note, path("../evil.md"))
        )

        assertEquals(
            List(4) { Outcome.Failure(NotesError.InvalidName) },
            outcomes
        )

        assertEquals(
            true,
            fakeFileSystem.exists(vaultPath("$IDEAS/Note.md"))
        )
    }

    @Test
    fun `an empty note and an empty folder are created where they were asked`() = runTest(testDispatcher) {
        val outcomes = listOf(
            operations().createFile(
                VAULT,
                path("$IDEAS/New note.md")
            ),
            operations().createFolder(VAULT, path("Drafts"))
        )

        assertEquals(
            listOf(Outcome.Success(Unit), Outcome.Success(Unit)),
            outcomes
        )

        assertEquals(
            listOf("", "true"),
            listOf(
                fakeFileSystem
                    .read(vaultPath("$IDEAS/New note.md")) { readUtf8() },
                fakeFileSystem
                    .metadata(vaultPath("Drafts"))
                    .isDirectory
                    .toString()
            )
        )
    }

    @Test
    fun `creating never overwrites and needs an existing parent folder`() = runTest(testDispatcher) {
        fakeFileSystem.writeNote("$IDEAS/Taken.md")

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.NameTaken("Taken.md")),
                Outcome.Failure(NotesError.NameTaken(IDEAS)),
                Outcome.Failure(NotesError.EntryMissing("Gone"))
            ),
            listOf(
                operations().createFile(VAULT, path("$IDEAS/Taken.md")),
                operations().createFolder(VAULT, path(IDEAS)),
                operations().createFile(VAULT, path("Gone/New note.md"))
            )
        )

        assertEquals(
            CONTENT,
            fakeFileSystem.read(vaultPath("$IDEAS/Taken.md")) { readUtf8() }
        )
    }

    @Test
    fun `a disk that refuses the change fails the operation`() = runTest(testDispatcher) {
        val operations = operations(refusing())

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.OperationFailed("New note.md")),
                Outcome.Failure(NotesError.OperationFailed("Drafts"))
            ),
            listOf(
                operations.createFile(VAULT, path("New note.md")),
                operations.createFolder(VAULT, path("Drafts"))
            )
        )
    }

    @Test
    fun `a folder moves with everything inside it`() = runTest(testDispatcher) {
        fakeFileSystem.writeNote("$IDEAS/Reading list.md")

        val outcome = operations().move(
            VAULT,
            path(IDEAS),
            path("Someday")
        )

        assertEquals(
            listOf(Outcome.Success(Unit), false, CONTENT),
            listOf(
                outcome,
                fakeFileSystem.exists(vaultPath(IDEAS)),
                fakeFileSystem
                    .read(vaultPath("Someday/Reading list.md")) { readUtf8() }
            )
        )
    }

    @Test
    fun `moving fails for a missing source, a name in use or a refusing disk, but allows a case change`() =
        runTest(testDispatcher) {
            fakeFileSystem.writeNote("$IDEAS/a.md")
            fakeFileSystem.writeNote("$IDEAS/b.md")

            assertEquals(
                listOf(
                    Outcome.Failure(NotesError.EntryMissing("Gone.md")),
                    Outcome.Failure(NotesError.NameTaken("b.md")),
                    Outcome.Failure(NotesError.OperationFailed("$IDEAS/a.md")),
                    Outcome.Success(Unit)
                ),
                listOf(
                    operations().move(
                        VAULT,
                        path("Gone.md"),
                        path("New.md")
                    ),
                    operations().move(
                        VAULT,
                        path("$IDEAS/a.md"),
                        path("$IDEAS/b.md")
                    ),
                    operations(fileSystem = refusing()).move(
                        VAULT,
                        path("$IDEAS/a.md"),
                        path("$IDEAS/c.md")
                    ),
                    operations().move(
                        VAULT,
                        path("$IDEAS/a.md"),
                        path("$IDEAS/A.md")
                    )
                )
            )
        }

    @Test
    fun `a case change never replaces another note on a disk where both names exist`() = runTest(testDispatcher) {
        fakeFileSystem.write(vaultPath("$IDEAS/foo.md")) { writeUtf8("lower") }
        fakeFileSystem.write(vaultPath("$IDEAS/Foo.md")) { writeUtf8("upper") }

        val outcome = operations().move(
            VAULT,
            path("$IDEAS/foo.md"),
            path("$IDEAS/Foo.md")
        )

        assertEquals(
            Outcome.Failure(error = NotesError.NameTaken("Foo.md")) to
                listOf("lower", "upper"),
            outcome to listOf("foo.md", "Foo.md").map { name ->
                fakeFileSystem.read(vaultPath("$IDEAS/$name")) { readUtf8() }
            }
        )
    }

    @Test
    fun `only an empty file is removed`() = runTest(testDispatcher) {
        fakeFileSystem
            .write(vaultPath("$IDEAS/Full.md")) { writeUtf8("text") }

        fakeFileSystem.write(vaultPath("$IDEAS/Empty.md")) {}

        operations().deleteEmptyFile(VAULT, path("$IDEAS/Full.md"))

        operations().deleteEmptyFile(VAULT, path("$IDEAS/Empty.md"))

        assertEquals(
            true to false,
            fakeFileSystem.exists(path = vaultPath("$IDEAS/Full.md")) to
                fakeFileSystem.exists(vaultPath("$IDEAS/Empty.md"))
        )
    }

    @Test
    fun `a folder that holds anything is kept, and an empty one is removed`() = runTest(testDispatcher) {
        fakeFileSystem.createDirectory(vaultPath("Empty"))
        fakeFileSystem.write(vaultPath("$IDEAS/Mine.md")) { writeUtf8("text") }

        assertEquals(
            listOf(true, false),
            listOf("Empty", IDEAS).map { operations().deleteEmptyFolder(VAULT, path(it)) }
        )

        assertEquals(
            listOf(false, true),
            listOf("Empty", "$IDEAS/Mine.md").map { fakeFileSystem.exists(vaultPath(it)) }
        )
    }

    @Test
    fun `anything on disk exists, hidden entries included`() = runTest(testDispatcher) {
        fakeFileSystem.writeNote(".obsidian/app.json")

        assertEquals(
            listOf(true, true, true, false),
            listOf(".obsidian/app.json", IDEAS, "", "Gone.md").map {
                operations().exists(VAULT, path(it))
            }
        )
    }

    private fun operations(fileSystem: FileSystem = fakeFileSystem): OkioNoteFileOperations = OkioNoteFileOperations(
        fileSystem,
        FakeAppDispatchers(testDispatcher),
        NoteLocks()
    )

    private fun refusing(): FileSystem = object : ForwardingFileSystem(fakeFileSystem) {
        override fun atomicMove(source: Path, target: Path) = throw IOException(DENIED)

        override fun createDirectory(dir: Path, mustCreate: Boolean) = throw IOException(DENIED)

        override fun sink(file: Path, mustCreate: Boolean): Sink = throw IOException(DENIED)
    }

    companion object {
        private const val CONTENT = "# Note\n"
        private const val DENIED = "Read-only file system"
        private const val IDEAS = "Ideas"
        private const val VAULT = "/home/ana/Notes"
    }
}
