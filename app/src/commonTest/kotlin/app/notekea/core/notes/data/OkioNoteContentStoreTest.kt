package app.notekea.core.notes.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FakeNoteFileAttributes
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.FileHandle
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class OkioNoteContentStoreTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fakeFileSystem = FakeFileSystem().apply {
        createDirectories(
            VAULT.toPath() / FOLDER
        )
    }
    private val attributes = FakeNoteFileAttributes()

    @Test
    fun `text round-trips exactly, byte order mark and windows line endings included`() = runTest(testDispatcher) {
        val text = "\uFEFF# Arepas\r\n\r\nSee [[Café con leche]].\r\n"
        writeNote(ORIGINAL)

        val written = store().write(VAULT, NOTE, text)

        assertEquals(
            Outcome.Success(value = Unit) to text,
            written to store().read(VAULT, NOTE)
        )

        assertEquals(
            listOf("Arepas.md"),
            fakeFileSystem.list(dir = VAULT.toPath() / FOLDER).map { it.name }
        )
    }

    @Test
    fun `a text is replaced only while the file holds what was expected`() = runTest(testDispatcher) {
        writeNote(ORIGINAL)

        val refused = store().replace(VAULT, NOTE, "older", TEXT)
        val untouched = store().read(VAULT, NOTE)
        val replaced = store().replace(VAULT, NOTE, ORIGINAL, TEXT)

        assertEquals(
            listOf<Any?>(Outcome.Failure(NotesError.ChangedOnDisk(NOTE.value)), ORIGINAL, Outcome.Success(Unit), TEXT),
            listOf(refused, untouched, replaced, store().read(VAULT, NOTE))
        )
    }

    @Test
    fun `a failed write leaves the note as it was and no temporary file behind`() = runTest(testDispatcher) {
        writeNote(ORIGINAL)

        val outcome = store(fileSystem = fakeFileSystem.refusingMoves()).write(
            VAULT,
            NOTE,
            "changed"
        )

        assertEquals(
            Outcome.Failure(error = NotesError.OperationFailed(NOTE.value)) to ORIGINAL,
            outcome to store().read(VAULT, NOTE)
        )

        assertEquals(
            listOf("Arepas.md"),
            fakeFileSystem.list(dir = VAULT.toPath() / FOLDER).map { it.name }
        )
    }

    @Test
    fun `a write cancelled between two tries of the move leaves no temporary file behind`() = runTest(testDispatcher) {
        writeNote(ORIGINAL)

        val write = launch {
            store(fileSystem = fakeFileSystem.refusingMoves()).write(
                VAULT,
                NOTE,
                TEXT
            )
        }

        runCurrent()
        write.cancelAndJoin()

        assertEquals(
            listOf("Arepas.md"),
            fakeFileSystem.list(dir = VAULT.toPath() / FOLDER).map { it.name }
        )
    }

    @Test
    fun `a temporary file that cannot be removed does not hide the failed save`() = runTest(testDispatcher) {
        writeNote(ORIGINAL)

        val refusingDeletes = object : ForwardingFileSystem(fakeFileSystem.refusingMoves()) {
            override fun delete(path: Path, mustExist: Boolean) = throw IOException(DENIED)
        }

        val outcome = store(fileSystem = refusingDeletes).write(
            VAULT,
            NOTE,
            TEXT
        )

        assertEquals(
            Outcome.Failure(NotesError.OperationFailed(NOTE.value)),
            outcome
        )
    }

    @Test
    fun `a move refused for a moment, as Windows does while the note is being read, is tried again`() =
        runTest(testDispatcher) {
            writeNote(ORIGINAL)

            val outcome = store(fileSystem = fakeFileSystem.refusingMoves(3)).write(
                VAULT,
                NOTE,
                TEXT
            )

            assertEquals(
                Outcome.Success(value = Unit) to TEXT,
                outcome to store().read(VAULT, NOTE)
            )

            assertEquals(
                listOf("Arepas.md"),
                fakeFileSystem.list(dir = VAULT.toPath() / FOLDER).map { it.name }
            )
        }

    @Test
    fun `a save reaches the disk before it replaces the note, so a power cut cannot lose both`() =
        runTest(testDispatcher) {
            writeNote(ORIGINAL)
            val steps = mutableListOf<String>()

            val recording = object : ForwardingFileSystem(fakeFileSystem) {
                override fun openReadWrite(
                    file: Path,
                    mustCreate: Boolean,
                    mustExist: Boolean
                ): FileHandle = RecordingFileHandle(
                    super.openReadWrite(
                        file,
                        mustCreate,
                        mustExist
                    ),
                    { steps += "flush" }
                )

                override fun atomicMove(source: Path, target: Path) {
                    steps += "move"
                    super.atomicMove(source, target)
                }
            }

            store(fileSystem = recording).write(VAULT, NOTE, TEXT)

            assertEquals(
                listOf("flush", "move"),
                steps
            )

            assertEquals(
                TEXT,
                store().read(VAULT, NOTE)
            )
        }

    @Test
    fun `the temporary file takes the note's attributes before it replaces the note`() = runTest(testDispatcher) {
        writeNote(ORIGINAL)
        var noteAtCopy: String? = null

        attributes.onCopy = {
            noteAtCopy = fakeFileSystem.read(VAULT.toPath() / NOTE.value) { readUtf8() }
        }

        store().write(VAULT, NOTE, TEXT)

        assertEquals(
            "$VAULT/${NOTE.value}",
            attributes.copies.single().first
        )

        assertEquals(
            "$VAULT/$FOLDER",
            attributes.copies
                .single()
                .second
                .substringBeforeLast("/")
        )

        assertEquals(ORIGINAL, noteAtCopy)
    }

    @Test
    fun `the temporary name has the same short length for every note, however long its name is`() =
        runTest(testDispatcher) {
            val longest = RelativePath("$FOLDER/${"é".repeat(126)}.md")

            store().write(VAULT, NOTE, TEXT)

            store().write(VAULT, longest, TEXT)

            assertEquals(
                listOf(TEMPORARY_NAME_BYTES, TEMPORARY_NAME_BYTES),
                attributes.copies.map { (_, temporary) ->
                    temporary.substringAfterLast("/").length
                }
            )
        }

    @Test
    fun `a note that is gone says so, and reads as null for who only needs the text`() = runTest(testDispatcher) {
        val gone = RelativePath("Gone.md")

        assertEquals(
            Outcome.Failure(error = NotesError.EntryMissing("Gone.md")) to null,
            store().readText(vaultPath = VAULT, path = gone) to store().read(
                VAULT,
                gone
            )
        )
    }

    @Test
    fun `a note in another encoding is never read as text, so it is never rewritten with replaced bytes`() =
        runTest(testDispatcher) {
            val latin1 = byteArrayOf('c'.code.toByte(), 'a'.code.toByte(), 'f'.code.toByte(), 0xE9.toByte())

            fakeFileSystem.write(VAULT.toPath() / NOTE.value) { write(latin1) }

            assertEquals(
                Outcome.Failure(NotesError.Unreadable(NOTE.value)),
                store().readText(VAULT, NOTE)
            )
        }

    private fun store(fileSystem: FileSystem = fakeFileSystem): OkioNoteContentStore = OkioNoteContentStore(
        fileSystem,
        FakeAppDispatchers(testDispatcher),
        attributes,
        NoteLocks()
    )

    private fun writeNote(content: String) {
        fakeFileSystem.write(VAULT.toPath() / NOTE.value) { writeUtf8(content) }
    }

    companion object {
        private const val DENIED = "File in use"
        private const val FOLDER = "Recipes"
        private const val ORIGINAL = "# Arepas\n"
        private const val TEMPORARY_NAME_BYTES = 21
        private const val TEXT = "# Arepas\n\nServe them warm.\n"
        private const val VAULT = "/home/ana/Notes"
        private val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
