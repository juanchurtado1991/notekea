package app.notekea.tree.data

import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class OkioNoteMetadataReaderTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fakeFileSystem = FakeFileSystem()
    private val reader = OkioNoteMetadataReader(
        fakeFileSystem,
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `every property keeps its type, and frontmatter that is not properties gives none`() = runTest(testDispatcher) {
        writeNote(
            "---\nrating: 4\nfinished: true\nread: 2026-03-02\nauthor: Frank\n---\nDune\n"
        )

        val typed = readNote()?.properties
        writeNote("---\nrating: 4\nnot a property\n---\nDune\n")

        assertEquals(
            listOf(
                NoteProperty(
                    "rating",
                    PropertyValue.Number("4")
                ),
                NoteProperty(
                    "finished",
                    PropertyValue.Checkbox(true)
                ),
                NoteProperty(
                    "read",
                    PropertyValue.Date(CalendarDate(2026, 3, 2))
                ),
                NoteProperty(
                    "author",
                    PropertyValue.Text("Frank")
                )
            ) to emptyList(),
            typed to readNote()?.properties
        )
    }

    @Test
    fun `a task's place is in the note's body, with or without frontmatter, and with any line breaks`() =
        runTest(testDispatcher) {
            listOf(
                "---\ntags: [a]\n---\n# Plan\n- [ ] Write\n",
                "Intro\n- [ ] Write\n",
                "---\r\ntags: [a]\r\n---\r\nIntro\r\n- [ ] Write\r\n",
                // One line pasted with another ending: the body keeps every line's own.
                "Intro\r\nMore\r\n- [ ] Write\r\nPasted\n",
                "Intro\r\nPasted\n- [ ] Write\r\n",
                "Intro\r\n- [ ] Write\n",
                "Intro\r\n- [ ] Write"
            ).forEach { content ->
                writeNote(content)

                val task = requireNotNull(readNote()).tasks.single()
                val body = NoteDocument.fromText(content).body

                // Up to its line feed, as the line is found again when the task is marked done.
                assertEquals(
                    listOf("- [ ] Write", body.lineEndAt(task.stateIndex)),
                    listOf(body.substring(task.stateIndex - 3, task.endIndex).trimEnd('\r'), task.endIndex)
                )
            }
        }

    @Test
    fun `frontmatter at the top of a note is read, and the body only for its tags`() = runTest(testDispatcher) {
        writeNote(
            "---\ntags: [travel]\n---\n\n# Lisbon trip #trip\n\n---\ntags: [body]\n---\n"
        )

        assertEquals(
            NoteMetadata(
                listOf("travel"),
                emptyList(),
                null,
                listOf("trip"),
                listOf(
                    NoteProperty(
                        "tags",
                        PropertyValue.Items(listOf("travel"))
                    )
                )
            ),
            readNote()
        )
    }

    @Test
    fun `a note without frontmatter keeps the tags of its first line`() = runTest(testDispatcher) {
        writeNote("#inbox to sort\nThen #later.\n")

        assertEquals(
            listOf("inbox", "later"),
            readNote()?.textTags
        )
    }

    // The code review of 2026-11-13: a first line of "---" never closed took the whole note's tags with it.
    @Test
    fun `a note that opens with a rule and never closes it keeps the tags of its text`() = runTest(testDispatcher) {
        writeNote("---\nA rule, then #inbox to sort.\nAnd #later.\n")

        assertEquals(
            listOf("inbox", "later"),
            readNote()?.textTags
        )
    }

    @Test
    fun `a line longer than the reader takes is cut, and the lines after it are still read`() =
        runTest(testDispatcher) {
            writeNote("#first " + "x".repeat(LONG_LINE) + " #lost\nThen #later.\n")

            assertEquals(
                listOf("first", "later"),
                readNote()?.textTags
            )
        }

    // The cut line was read as ended by a line feed alone: every task of the note was one place off.
    @Test
    fun `a line cut in a note with Windows line endings leaves its tasks where they are`() = runTest(testDispatcher) {
        // Its return at the end of a part read, and in the middle of one.
        val places = listOf(1024 * 1024 - 1, 2 * 1024 * 1024 - 1, LONG_LINE + 5).map { length ->
            writeNote("Intro\r\n- [ ] Write\r\n" + "x".repeat(length) + "\r\nEnd\r\n")
            readNote()?.tasks?.map { it.stateIndex to it.endIndex }
        }

        assertEquals(List(3) { listOf(9 to 17) }, places)
    }

    @Test
    fun `windows line endings, a byte order mark and fences with trailing spaces are accepted`() =
        runTest(testDispatcher) {
            writeNote("\uFEFF---  \r\ntitle: Arepas\r\n--- \r\nBody\r\n")

            assertEquals(
                "Arepas",
                readNote()?.title
            )
        }

    // Bug hunt K2: the reader closed on `...` and the editor did not, so a task listed there was never toggled.
    @Test
    fun `the frontmatter ends where the note's document says, so a task's place is in its body`() =
        runTest(testDispatcher) {
            listOf(
                "---\ntitle: Plan\n--- \n- [ ] Write\n",
                "---\ntitle: Plan\n...\n- [ ] Write\n"
            ).forEach { content ->
                writeNote(content)

                val task = requireNotNull(readNote()).tasks.single()
                val body = NoteDocument.fromText(content).body

                // Up to its line feed, as the line is found again when the task is marked done.
                assertEquals(
                    listOf("- [ ] Write", body.lineEndAt(task.stateIndex)),
                    listOf(body.substring(task.stateIndex - 3, task.endIndex).trimEnd('\r'), task.endIndex)
                )
            }
        }

    @Test
    fun `no frontmatter, a late fence or an unclosed block mean no metadata`() = runTest(testDispatcher) {
        val contents = listOf(
            "# Welcome\n\ntags: [x]\n",
            "\n---\ntags: [x]\n---\n",
            "---\ntags: [x]\n",
            ""
        )

        assertEquals(
            List(contents.size) { NoteMetadata.NONE },
            contents.map {
                writeNote(it)
                readNote()
            }
        )
    }

    @Test
    fun `a frontmatter block longer than the limit is not read`() = runTest(testDispatcher) {
        val longLine = "x".repeat(OkioNoteMetadataReader.MAX_FRONTMATTER_CHARACTERS + 1)
        writeNote("---\ntitle: Huge\nnote: $longLine\n---\n")
        assertEquals(NoteMetadata.NONE, readNote())
    }

    @Test
    fun `a note that cannot be read gives no metadata at all`() = runTest(testDispatcher) {
        assertEquals(
            null,
            reader.read(VAULT, RelativePath("Gone.md"))
        )
    }

    private suspend fun readNote(): NoteMetadata? = reader.read(
        VAULT,
        RelativePath(NOTE)
    )

    private fun writeNote(content: String) {
        fakeFileSystem.createDirectories(VAULT.toPath())
        fakeFileSystem.write(VAULT.toPath() / NOTE) { writeUtf8(content) }
    }

    companion object {
        const val LONG_LINE = 3 * 1024 * 1024
        private const val NOTE = "Note.md"
        private const val VAULT = "/home/ana/Notes"
    }
}
