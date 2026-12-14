package app.notekea.query.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals

class BuildBoardUseCaseTest {
    private val build = BuildBoardUseCase()

    private fun note(
        name: String,
        vararg properties: NoteProperty,
        tags: List<String> = emptyList()
    ) = NoteEntry(
        file = NoteFile(path = RelativePath(value = "$name.md"), size = null, modifiedAt = null),
        metadata = NoteMetadata.NONE.copy(
            tags = tags,
            properties = properties.toList()
        )
    )

    private fun text(key: String, value: String) = NoteProperty(
        key = key,
        value = PropertyValue.Text(text = value)
    )

    private fun board(notes: List<NoteEntry>, groupBy: String = "status") = build(
        rows = notes.map { QueryRow(path = it.file.path, cells = emptyList()) },
        notes = notes,
        groupBy = groupBy,
        statuses = STATUSES
    )

    private fun List<BoardColumn>.shown() = map { column ->
        column.value to column.cards.map { it.path.value }
    }

    @Test
    fun `the statuses are the columns in their order, even empty, then other values, and a note without one is on none`() {
        val notes = listOf(
            note("Plan", text(key = "status", value = "DONE")),
            note("Draft", text(key = "Status", value = "TODO")),
            note("Idea"),
            note("Old", text(key = "status", value = "ARCHIVED"))
        )

        assertEquals(
            expected = listOf(
                "TODO" to listOf("Draft.md"),
                "IN PROGRESS" to emptyList(),
                "DONE" to listOf("Plan.md"),
                "ARCHIVED" to listOf("Old.md")
            ),
            actual = board(notes = notes).shown()
        )
    }

    @Test
    fun `a status written in another case is in its status's column`() {
        val notes = listOf(note("Plan", text(key = "status", value = "done")))

        assertEquals(
            expected = listOf("TODO" to emptyList(), "IN PROGRESS" to emptyList(), "DONE" to listOf("Plan.md")),
            actual = board(notes = notes).shown()
        )
    }

    @Test
    fun `grouped by another property, its values are the columns, and a card shows its other properties and tags`() {
        val date = CalendarDate(year = 2026, month = 12, day = 20)

        val due = NoteProperty(
            key = "due",
            value = PropertyValue.Date(date = date)
        )

        val notes = listOf(
            note(
                "Trip",
                text(key = "area", value = "home"),
                due,
                tags = listOf("travel")
            )
        )

        val board = board(notes = notes, groupBy = "area")

        assertEquals(
            expected = listOf("home" to listOf("Trip.md")),
            actual = board.shown()
        )

        assertEquals(
            expected = listOf(due),
            actual = board.single().cards.single().properties
        )

        assertEquals(
            expected = listOf("travel"),
            actual = board.single().cards.single().tags
        )
    }

    private companion object {
        val STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
