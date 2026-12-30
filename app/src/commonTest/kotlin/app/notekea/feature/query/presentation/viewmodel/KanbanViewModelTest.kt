package app.notekea.feature.query.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.feature.query.domain.QueryCondition
import app.notekea.feature.query.domain.QueryFilter
import app.notekea.feature.query.domain.QuerySort
import app.notekea.feature.query.presentation.model.QueryEffect
import app.notekea.feature.query.presentation.model.QueryIntent
import app.notekea.feature.query.presentation.model.QueryView
import app.notekea.feature.query.presentation.viewmodel.QueryTestData.DUNE
import app.notekea.feature.query.presentation.viewmodel.QueryTestData.NOTES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class KanbanViewModelTest : QueryViewModelTestBase(PropertyPreferences(statuses = listOf("TODO", "DONE"))) {
    private fun columns() = viewModel.state.value.board.map { column ->
        column.value to column.cards.map { it.path.nameWithoutExtension }
    }

    @Test
    fun `the board's columns are the person's statuses, and a status added there is one more`() =
        runTest(testDispatcher) {
            show()

            assertEquals(listOf("TODO" to emptyList<String>(), "DONE" to emptyList()), columns())

            properties.kept.value = PropertyPreferences(statuses = listOf("TODO", "WAITING", "DONE"))
            advanceUntilIdle()

            assertEquals(listOf("TODO", "WAITING", "DONE"), columns().map { it.first })
        }

    @Test
    fun `a card dropped on a column writes that status in its note, and moves there at once`() =
        runTest(testDispatcher) {
            store.texts[DUNE] = "Dune\n"
            show()

            viewModel.onIntent(QueryIntent.OnCardMove(DUNE, "DONE"))
            advanceUntilIdle()

            assertEquals("---\nstatus: DONE\n---\nDune\n", store.texts[DUNE])

            assertEquals("DONE" to listOf("Dune"), columns()[1])
        }

    @Test
    fun `a card of a list moves by its first item, and keeps the others`() = runTest(testDispatcher) {
        store.texts[DUNE] = "---\nauthors: [Ana, Luis, Eva]\n---\nDune\n"

        val authors = NoteProperty("authors", PropertyValue.Items(listOf("Ana", "Luis", "Eva")))
        val dune = NOTES.first()
        val listed = dune.copy(metadata = dune.metadata.copy(properties = listOf(authors)))

        viewModel.onIntent(QueryIntent.OnNotesChange(listOf(listed)))
        viewModel.onIntent(QueryIntent.OnShownChange(true))
        viewModel.onIntent(QueryIntent.OnGroupChange("authors"))
        advanceUntilIdle()

        viewModel.onIntent(QueryIntent.OnCardMove(DUNE, "Eva"))
        advanceUntilIdle()

        assertEquals("---\nauthors: [Eva, Luis]\n---\nDune\n", store.texts[DUNE])
        assertEquals(listOf("Eva" to listOf("Dune")), columns())
    }

    @Test
    fun `a filter shows the table, with every property the notes found have`() = runTest(testDispatcher) {
        show()

        viewModel.onIntent(QueryIntent.OnSortChange(QuerySort("rating")))
        advanceUntilIdle()
        assertEquals(QueryView.BOARD, viewModel.state.value.view)

        val rated = QueryFilter(
            QueryCondition.MORE_THAN,
            "rating",
            "3"
        )

        viewModel.onIntent(QueryIntent.OnFilterAdd(rated))
        advanceUntilIdle()

        assertEquals(QueryView.TABLE, viewModel.state.value.view)
        assertEquals(listOf("rating"), viewModel.state.value.result.columns)
    }

    @Test
    fun `a new note in a column starts with its status and opens`() = runTest(testDispatcher) {
        val created = RelativePath("Untitled.md")
        store.texts[created] = ""
        val opened = mutableListOf<QueryEffect>()
        show()

        val collector = launch {
            viewModel.effects.collect { opened += it }
        }

        viewModel.onIntent(QueryIntent.OnCardAdd("TODO", "Untitled"))
        advanceUntilIdle()

        collector.cancel()

        assertEquals("---\nstatus: TODO\n---\n", store.texts[created])

        assertEquals(QueryEffect.OpenNote(created), opened.last())
    }
}
