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

class RunQueryUseCaseTest {
    private val run = RunQueryUseCase()

    @Test
    fun `numbers compare by value, not as text`() {
        assertEquals(
            listOf("Dune", "Sapiens"),
            namesOf(filter(QueryCondition.MORE_THAN, "rating", "9"))
        )

        assertEquals(
            listOf("Emma"),
            namesOf(filter(QueryCondition.LESS_THAN, "rating", "9"))
        )

        assertEquals(
            listOf("Dune"),
            namesOf(filter(QueryCondition.IS, "rating", "10.0"))
        )
    }

    // "4 or more" was asked as "more than 3", which took a 3.5 too.
    @Test
    fun `at least and at most take the number itself, and nothing past it`() {
        assertEquals(
            listOf(listOf("Dune", "Sapiens"), listOf("Emma", "Sapiens"), listOf("Dune")),
            listOf(
                namesOf(filter(QueryCondition.AT_LEAST, "rating", "9.5")),
                namesOf(filter(QueryCondition.AT_MOST, "rating", "9.5")),
                namesOf(filter(QueryCondition.AT_LEAST, "rating", "9.6"))
            )
        )
    }

    @Test
    fun `dates compare as days`() {
        assertEquals(
            listOf("Dune"),
            namesOf(filter(QueryCondition.AFTER, "read", "2026-03-01"))
        )

        assertEquals(
            listOf("Emma"),
            namesOf(filter(QueryCondition.BEFORE, "read", "2026-03-02"))
        )
    }

    @Test
    fun `text and lists match whole or in part, ignoring case`() {
        assertEquals(
            listOf("Dune"),
            namesOf(filter(QueryCondition.IS, "author", "frank herbert"))
        )

        assertEquals(
            listOf("Dune"),
            namesOf(filter(QueryCondition.CONTAINS, "author", "HERB"))
        )

        assertEquals(
            listOf("Emma"),
            namesOf(filter(QueryCondition.IS, "genres", "Romance"))
        )

        assertEquals(
            listOf("Sapiens"),
            namesOf(filter(QueryCondition.IS, "finished", "false"))
        )
    }

    @Test
    fun `is empty takes notes without the property, or with nothing in it`() {
        assertEquals(
            listOf("Emma", "Plan", "Sapiens"),
            namesOf(filter(QueryCondition.IS_EMPTY, "author", ""))
        )
    }

    @Test
    fun `a folder takes the notes inside it, a tag its nested ones and the ones in the text`() {
        assertEquals(
            listOf("Dune", "Emma", "Sapiens"),
            namesOf(QueryFilter(QueryCondition.IN_FOLDER, value = "Books/"))
        )

        assertEquals(
            listOf("Dune", "Plan"),
            namesOf(QueryFilter(QueryCondition.HAS_TAG, value = "#space"))
        )
    }

    @Test
    fun `every filter must pass`() {
        val query = VaultQuery(
            listOf(
                filter(QueryCondition.MORE_THAN, "rating", "1"),
                filter(QueryCondition.CONTAINS, "author", "frank")
            )
        )

        assertEquals(listOf("Dune"), namesOf(query))
    }

    @Test
    fun `rows sort by the property, notes without it last, and by name otherwise`() {
        assertEquals(
            listOf("Dune", "Sapiens", "Emma", "Plan"),
            namesOf(
                VaultQuery(
                    sort = QuerySort("rating", true)
                )
            )
        )

        assertEquals(
            listOf("Emma", "Sapiens", "Dune", "Plan"),
            namesOf(VaultQuery(sort = QuerySort("rating")))
        )

        assertEquals(
            listOf("Dune", "Emma", "Plan", "Sapiens"),
            namesOf(VaultQuery())
        )
    }

    // "books with rating" is run as "rating is" and no value: the 4B was told nothing was found (the loop's seventh
    // run), read four of five books and added their ratings.
    @Test
    fun `is with no value keeps the notes that have the property`() {
        assertEquals(
            listOf("Dune", "Emma", "Sapiens"),
            namesOf(filter(QueryCondition.IS, "rating", ""))
        )
    }

    @Test
    fun `a sort over mixed types keeps one order`() {
        val notes = listOf("1.5", "1.10").map { note("Books/$it.md", number("v", it)) } +
            note("Books/text.md", text("v", "1.7"))

        val rows = run(VaultQuery(sort = QuerySort("v")), notes).rows

        assertEquals(
            listOf("1.10", "1.5", "text"),
            rows.map { it.path.nameWithoutExtension }
        )
    }

    @Test
    fun `cells follow the columns, the query's own properties when none are chosen`() {
        val chosen = run(VaultQuery(columns = listOf("rating", "due")), listOf(NOTES.first()))

        val derived = run(VaultQuery(listOf(filter(QueryCondition.IS, "rating", "10"))), NOTES)

        assertEquals(
            listOf(NoteProperty("rating", PropertyValue.Number("10")), null),
            chosen.rows.single().cells
        )

        assertEquals(listOf("rating"), derived.columns)
    }

    @Test
    fun `a property no note has is told apart from a query with no matches`() {
        val query = VaultQuery(
            listOf(filter(QueryCondition.IS, "mood", "calm")),
            columns = listOf("author")
        )

        assertEquals(
            listOf("mood"),
            run(query, NOTES).unknown
        )
    }

    private fun filter(
        condition: QueryCondition,
        property: String,
        value: String
    ) = QueryFilter(condition, property, value)

    private fun namesOf(filter: QueryFilter): List<String> = namesOf(
        VaultQuery(listOf(filter))
    )

    private fun namesOf(query: VaultQuery): List<String> = run(query, NOTES).rows.map {
        it.path.nameWithoutExtension
    }

    private companion object {
        fun number(key: String, text: String) = NoteProperty(key, PropertyValue.Number(text))

        fun text(key: String, text: String) = NoteProperty(key, PropertyValue.Text(text))

        fun date(key: String, day: Int) = NoteProperty(
            key,
            PropertyValue.Date(CalendarDate(2026, 3, day))
        )

        fun note(
            path: String,
            vararg properties: NoteProperty,
            tags: List<String> = emptyList(),
            textTags: List<String> = emptyList()
        ) = NoteEntry(
            NoteFile(RelativePath(path), null, null),
            NoteMetadata(
                tags,
                emptyList(),
                null,
                textTags,
                properties.toList()
            )
        )

        val NOTES = listOf(
            note(
                "Books/Dune.md",
                number("rating", "10"),
                text("author", "Frank Herbert"),
                date("read", 2),
                tags = listOf("space/opera")
            ),
            note(
                "Books/Sapiens.md",
                number("rating", "9.5"),
                text("author", ""),
                NoteProperty("finished", PropertyValue.Checkbox(false))
            ),
            note(
                "Books/Emma.md",
                number("rating", "2"),
                date("read", 1),
                NoteProperty("genres", PropertyValue.Items(listOf("classic", "romance")))
            ),
            note("Plan.md", textTags = listOf("space"))
        )
    }
}
