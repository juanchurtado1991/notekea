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
        NoteFile(RelativePath("$name.md"), null, null),
        NoteMetadata.NONE.copy(
            tags,
            properties = properties.toList()
        )
    )

    private fun text(key: String, value: String) = NoteProperty(
        key,
        PropertyValue.Text(value)
    )

    private fun board(notes: List<NoteEntry>, groupBy: String = "status") = build(
        notes.map { QueryRow(it.file.path, emptyList()) },
        notes,
        groupBy,
        STATUSES
    )

    private fun List<BoardColumn>.shown() = map { column ->
        column.value to column.cards.map { it.path.value }
    }

    @Test
    fun `the statuses are the columns in their order, even empty, then other values, and a note without one is on none`() {
        val notes = listOf(
            note("Plan", text("status", "DONE")),
            note("Draft", text("Status", "TODO")),
            note("Idea"),
            note("Old", text("status", "ARCHIVED"))
        )

        assertEquals(
            listOf(
                "TODO" to listOf("Draft.md"),
                "IN PROGRESS" to emptyList(),
                "DONE" to listOf("Plan.md"),
                "ARCHIVED" to listOf("Old.md")
            ),
            board(notes).shown()
        )
    }

    @Test
    fun `a status written in another case is in its status's column`() {
        val notes = listOf(note("Plan", text("status", "done")))

        assertEquals(
            listOf("TODO" to emptyList(), "IN PROGRESS" to emptyList(), "DONE" to listOf("Plan.md")),
            board(notes).shown()
        )
    }

    @Test
    fun `grouped by another property, its values are the columns, and a card shows its other properties and tags`() {
        val date = CalendarDate(2026, 12, 20)

        val due = NoteProperty(
            "due",
            PropertyValue.Date(date)
        )

        val notes = listOf(
            note(
                "Trip",
                text("area", "home"),
                due,
                tags = listOf("travel")
            )
        )

        val board = board(notes, "area")

        assertEquals(
            listOf("home" to listOf("Trip.md")),
            board.shown()
        )

        assertEquals(
            listOf(due),
            board
                .single()
                .cards
                .single()
                .properties
        )

        assertEquals(
            listOf("travel"),
            board
                .single()
                .cards
                .single()
                .tags
        )
    }

    private companion object {
        val STATUSES = listOf("TODO", "IN PROGRESS", "DONE")
    }
}
