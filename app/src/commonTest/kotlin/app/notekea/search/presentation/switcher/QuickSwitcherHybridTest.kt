package app.notekea.search.presentation.switcher

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.search.domain.PassageResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** The palette takes the hybrid search's answer over the exact words it already shows. */
class QuickSwitcherHybridTest {
    private val exact = listOf(row(SONG), row(ARANCINI))

    @Test
    fun `passages come first, with where they are, then what only the exact words found, and the selection stays`() {
        val state = QuickSwitcherState(
            mode = QuickSwitcherMode.CONTENT,
            query = "corn",
            rows = exact,
            selectedIndex = 1
        )

        val answered = reduceHybridAnswer(
            state,
            exact,
            Outcome.Success(listOf(passage(AREPAS)))
        )

        assertEquals(
            listOf(AREPAS, SONG, ARANCINI),
            answered.rows.map { it.path }
        )

        assertEquals(
            Triple(2, "Recipes › Dough", 4..8),
            Triple(
                answered.selectedIndex,
                answered.rows.first().folder,
                answered.rows.first().passage
            )
        )
    }

    @Test
    fun `a note with every word always stays, and passages found by meaning give way`() {
        val tenExact = (0 until 10).map { row(RelativePath("Exact $it.md")) }

        val state = QuickSwitcherState(
            mode = QuickSwitcherMode.CONTENT,
            query = "corn",
            rows = tenExact
        )

        val byMeaning = (0 until 10).map { passage(RelativePath("Meaning $it.md")) }

        val answered = reduceHybridAnswer(state, tenExact, Outcome.Success(byMeaning))

        assertEquals(
            tenExact.map { it.path },
            answered.rows.map { it.path }
        )
    }

    @Test
    fun `a search that could not run keeps the exact words and says so`() {
        val state = QuickSwitcherState(
            mode = QuickSwitcherMode.CONTENT,
            query = "corn",
            rows = exact
        )

        val answered = reduceHybridAnswer(state, exact, Outcome.Failure(IndexRunError.Model))

        assertEquals(
            Triple(listOf(SONG, ARANCINI), true, false),
            Triple(
                answered.rows.map { it.path },
                answered.showsExactWords,
                answered.isSearching
            )
        )
    }

    @Test
    fun `only content search with something typed tells that the index is not ready`() {
        val notReady = QuickSwitcherState(
            mode = QuickSwitcherMode.CONTENT,
            query = "corn",
            isIndexReady = false
        )

        assertEquals(
            listOf(true, false, false),
            listOf(
                notReady.showsExactWords,
                notReady.copy(query = "").showsExactWords,
                notReady.copy(mode = QuickSwitcherMode.NOTES).showsExactWords
            )
        )
    }

    private fun row(path: RelativePath) = QuickSwitcherRow(
        path,
        path.nameWithoutExtension
    )

    private fun passage(path: RelativePath) = PassageResult(
        entry(path.value),
        "Mix the corn flour.",
        listOf(8..11),
        4..8,
        "Dough"
    )

    private companion object {
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val ARANCINI = RelativePath("Arancini.md")
        val SONG = RelativePath("Song.md")
    }
}
