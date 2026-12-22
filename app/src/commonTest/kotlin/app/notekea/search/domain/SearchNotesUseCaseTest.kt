package app.notekea.search.domain

import app.notekea.core.notes.domain.FuzzyMatcher
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchNotesUseCaseTest {
    private val search = SearchNotesUseCase(
        FuzzyMatcher(),
        NaturalNameComparator()
    )
    private val notes = listOf(
        entry(AREPAS, 3),
        entry(
            CAFE,
            1,
            NoteMetadata.NONE.copy(aliases = listOf("Morning coffee"))
        ),
        entry(PREPARE, 2),
        entry(
            WELCOME,
            metadata = NoteMetadata.NONE.copy(title = "Start here")
        )
    )

    @Test
    fun `notes match by name, best first, down to letters scattered in an alias`() {
        // "Start here" (Welcome's title) holds a, r and e in order, far apart, so it comes last.
        assertEquals(
            listOf(AREPAS, CAFE, PREPARE, WELCOME),
            paths(
                search(notes, "are")
            )
        )
    }

    @Test
    fun `an alias or the frontmatter title matches too, and says so with its own highlight`() {
        assertEquals(
            listOf(
                NoteSearchResult(
                    notes[1],
                    NoteMatchField.ALIAS,
                    "Morning coffee",
                    listOf(0..6)
                ),
                NoteSearchResult(
                    notes[3],
                    NoteMatchField.ALIAS,
                    "Start here",
                    listOf(0..4)
                )
            ),
            listOf("morning", "start").map { search(notes, it).single() }
        )
    }

    @Test
    fun `the name wins over an alias that matches as well`() {
        val note = entry(
            AREPAS,
            metadata = NoteMetadata.NONE.copy(aliases = listOf("Arepas reina"))
        )

        assertEquals(
            NoteMatchField.NAME,
            search(listOf(note), "arepas").single().field
        )
    }

    @Test
    fun `a search with a slash also matches the path`() {
        assertEquals(
            listOf(listOf(NoteMatchField.PATH), emptyList()),
            listOf("rec/are", "recare").map { query ->
                search(notes = notes, query = query)
                    .filter {
                        it.note == notes[0]
                    }.map { it.field }
            }
        )
    }

    @Test
    fun `an empty search lists the most recently modified notes, up to the limit`() {
        val results = search(notes, " ", 3)

        assertEquals(
            listOf(AREPAS, PREPARE, CAFE),
            paths(results)
        )

        assertEquals(
            setOf(NoteMatchField.RECENT),
            results.map { it.field }.toSet()
        )
    }

    private fun paths(results: List<NoteSearchResult>): List<String> = results.map {
        it.note.file.path.value
    }

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val CAFE = "Recipes/Café con leche y arepas.md"
        private const val PREPARE = "Prepare dough.md"
        private const val WELCOME = "Welcome.md"
    }
}
