package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** What an indexing run does: only the notes that are new, changed or of another version. */
class PlanIndexUseCaseTest {
    private val plan = PlanIndexUseCase()

    @Test
    fun `new, changed and other-version notes are read, gone ones removed, the rest left`() {
        val notes = listOf(
            file("Recipes/Arepas.md", 10),
            file("Books/Dune.md", 20),
            file("Trip.md", 31),
            file("Old version.md", 40),
            file("New.md", 50)
        )

        val indexed = listOf(
            indexed(
                file("Recipes/Arepas.md", 10)
            ),
            indexed(
                file("Books/Dune.md", 20)
            ),
            indexed(
                file("Trip.md", 30)
            ),
            indexed(
                file("Old version.md", 40),
                "old"
            ),
            indexed(
                file("Deleted.md", 60)
            )
        )

        val result = plan(notes, indexed, VERSION)

        assertEquals(
            IndexPlan(
                listOf(
                    file("New.md", 50),
                    file("Old version.md", 40),
                    file("Trip.md", 31)
                ),
                listOf(RelativePath("Deleted.md")),
                2
            ),
            result
        )
    }

    @Test
    fun `a note whose size or date the file system cannot tell is always read`() {
        val unknown = NoteFile(
            RelativePath("Note.md"),
            null,
            null
        )

        val result = plan(
            listOf(unknown),
            listOf(indexed(unknown)),
            VERSION
        )

        assertEquals(listOf(unknown), result.read)
    }

    // Audit: a skipped note left no trace, so every run read it, and embedded it, again.
    @Test
    fun `a note left out stays out until it changes, and tells why`() {
        val huge = file("Huge.md", 10)

        val changed = file("Long.md", 20)

        val gone = file("Gone.md", 30)

        val indexed = listOf(huge, changed.copy(size = 21), gone).map {
            indexed(file = it).copy(skipReason = SkipReason.TOO_LARGE)
        }

        val result = plan(
            listOf(huge, changed),
            indexed,
            VERSION
        )

        assertEquals(
            IndexPlan(
                listOf(changed),
                listOf(gone.path),
                1,
                listOf(
                    SkippedNote(huge.path, SkipReason.TOO_LARGE)
                )
            ),
            result
        )
    }

    @Test
    fun `nothing to do when every note is indexed as it is`() {
        val notes = listOf(
            file("A.md", 1),
            file("B.md", 2)
        )

        val result = plan(
            notes,
            notes.map { indexed(it) },
            VERSION
        )

        assertEquals(
            Triple(true, 2, 0),
            Triple(result.isEmpty, result.unchanged, result.read.size)
        )
    }

    private companion object {
        const val VERSION = "v1"
        val DATE = Instant.parse("2026-11-03T10:00:00Z")

        fun file(path: String, size: Long) = NoteFile(
            RelativePath(path),
            size,
            DATE
        )

        fun indexed(file: NoteFile, version: String = VERSION) = IndexedNote(
            file,
            "hash-${file.path.value}",
            version
        )
    }
}
