package app.notekea.query.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.CreateNotes
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.query.data.GhostQueryJsonReader
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QuerySort
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.SaveQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.query.presentation.model.QueryEffect
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryView
import app.notekea.query.presentation.viewmodel.QueryTestData.DUNE
import app.notekea.query.presentation.viewmodel.QueryTestData.NOTES
import app.notekea.query.presentation.viewmodel.QueryTestData.VAULT
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class KanbanViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val files = FakeNoteFileOperations()
    private val properties =
        FakePropertyPreferencesStore(PropertyPreferences(statuses = listOf("TODO", "DONE")))

    private val viewModel by lazy {
        val apply = ApplyLinkUpdatesUseCase(noteContentStore = store)

        QueryViewModel(
            vaultPath = VAULT,
            runQuery = RunQueryUseCase(),
            buildCatalog = BuildQueryCatalogUseCase(),
            setProperty = SetPropertyUseCase(noteContentStore = store, applyLinkUpdates = apply),
            saveQuery = SaveQueryUseCase(store, apply, QueryYaml()),
            preferencesStore = KeptQuery(),
            translateQuery = TranslateQueryUseCase(FakeLlmEngine(), GhostQueryJsonReader()),
            localCalendar = FakeLocalCalendar(),
            clock = Clock.System,
            dispatchers = FakeAppDispatchers(dispatcher = testDispatcher),
            propertyPreferences = properties,
            createNote = CreateNotes.withoutProperties(operations = files),
            modelReadiness = FakeModelReadinessSource()
        )
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(
        context = testDispatcher,
        testBody = block
    )

    private fun TestScope.show() {
        viewModel.onIntent(intent = QueryIntent.OnNotesChange(notes = NOTES))
        viewModel.onIntent(intent = QueryIntent.OnShownChange(isShown = true))
        advanceUntilIdle()
    }

    private fun columns() = viewModel.state.value.board.map { column ->
        column.value to column.cards.map { it.path.nameWithoutExtension }
    }

    @Test
    fun `the board's columns are the person's statuses, and a status added there is one more`() =
        test {
            show()

            assertEquals(
                expected = listOf("TODO" to emptyList<String>(), "DONE" to emptyList()),
                actual = columns()
            )

            properties.kept.value = PropertyPreferences(statuses = listOf("TODO", "WAITING", "DONE"))
            advanceUntilIdle()

            assertEquals(
                expected = listOf("TODO", "WAITING", "DONE"),
                actual = columns().map { it.first }
            )
        }

    @Test
    fun `a card dropped on a column writes that status in its note, and moves there at once`() =
        test {
            store.texts[DUNE] = "Dune\n"
            show()

            viewModel.onIntent(intent = QueryIntent.OnCardMove(path = DUNE, value = "DONE"))
            advanceUntilIdle()

            assertEquals(
                expected = "---\nstatus: DONE\n---\nDune\n",
                actual = store.texts[DUNE]
            )

            assertEquals(
                expected = "DONE" to listOf("Dune"),
                actual = columns()[1]
            )
        }

    @Test
    fun `a filter shows the table, with every property the notes found have`() = test {
        show()

        viewModel.onIntent(intent = QueryIntent.OnSortChange(sort = QuerySort(property = "rating")))
        advanceUntilIdle()
        assertEquals(expected = QueryView.BOARD, actual = viewModel.state.value.view)

        val rated = QueryFilter(
            condition = QueryCondition.MORE_THAN,
            property = "rating",
            value = "3"
        )

        viewModel.onIntent(intent = QueryIntent.OnFilterAdd(filter = rated))
        advanceUntilIdle()

        assertEquals(expected = QueryView.TABLE, actual = viewModel.state.value.view)
        assertEquals(expected = listOf("rating"), actual = viewModel.state.value.result.columns)
    }

    @Test
    fun `a new note in a column starts with its status and opens`() = test {
        val created = RelativePath(value = "Untitled.md")
        store.texts[created] = ""
        val opened = mutableListOf<QueryEffect>()
        show()

        val collector = launch {
            viewModel.effects.collect { opened += it }
        }

        viewModel.onIntent(intent = QueryIntent.OnCardAdd(value = "TODO", name = "Untitled"))
        advanceUntilIdle()

        collector.cancel()

        assertEquals(
            expected = "---\nstatus: TODO\n---\n",
            actual = store.texts[created]
        )

        assertEquals(
            expected = QueryEffect.OpenNote(path = created),
            actual = opened.last()
        )
    }
}
