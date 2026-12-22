package app.notekea.query.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.notes.domain.CreateNotes
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.query.data.GhostQueryJsonReader
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryCondition
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QueryKey
import app.notekea.query.domain.QueryPreferencesStore
import app.notekea.query.domain.QuerySort
import app.notekea.query.domain.QueryValueKind
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.SaveQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.query.domain.VaultQuery
import app.notekea.query.presentation.model.QueryEffect
import app.notekea.query.presentation.model.QueryEffect.NoteRewritten
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryNotice
import app.notekea.query.presentation.viewmodel.QueryTestData.DUNE
import app.notekea.query.presentation.viewmodel.QueryTestData.NOTES
import app.notekea.query.presentation.viewmodel.QueryTestData.VAULT
import app.notekea.query.presentation.viewmodel.QueryTestData.note
import app.notekea.query.presentation.viewmodel.QueryTestData.rating
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class QueryViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val preferences = KeptQuery()
    private val viewModel by lazy {
        val apply = ApplyLinkUpdatesUseCase(store)

        QueryViewModel(
            VAULT,
            RunQueryUseCase(),
            BuildQueryCatalogUseCase(),
            SetPropertyUseCase(store, apply),
            SaveQueryUseCase(store, apply, QueryYaml()),
            preferences,
            TranslateQueryUseCase(FakeLlmEngine(), GhostQueryJsonReader()),
            FakeLocalCalendar(),
            Clock.System,
            FakeAppDispatchers(testDispatcher),
            FakePropertyPreferencesStore(),
            CreateNotes.withoutProperties(FakeNoteFileOperations()),
            FakeModelReadinessSource()
        )
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(
        testDispatcher,
        testBody = block
    )

    private fun TestScope.show() {
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES))
        viewModel.onIntent(QueryIntent.OnShownChange(true))
        advanceUntilIdle()
    }

    private fun names(): List<String> = viewModel
        .state
        .value
        .result
        .rows
        .map { it.path.nameWithoutExtension }

    @Test
    fun `nothing runs until the tab shows, and then it lists the notes and what they offer`() = test {
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES))
        advanceUntilIdle()
        val before = viewModel.state.value.isLoading

        show()

        assertTrue(before)

        assertEquals(
            listOf("Dune", "Emma"),
            names()
        )

        assertEquals(
            listOf(
                QueryKey("rating", QueryValueKind.NUMBER)
            ),
            viewModel.state.value.catalog.keys
        )
    }

    @Test
    fun `a closed tab stops following the vault`() = test {
        show()
        viewModel.onIntent(QueryIntent.OnShownChange(false))
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES.take(1)))
        advanceUntilIdle()

        assertEquals(
            listOf("Dune", "Emma"),
            names()
        )
    }

    @Test
    fun `the last column shown can be hidden`() = test {
        val rated = QueryFilter(
            QueryCondition.MORE_THAN,
            "rating",
            "1"
        )

        show()
        viewModel.onIntent(QueryIntent.OnFilterAdd(rated))
        viewModel.onIntent(QueryIntent.OnColumnToggle("rating"))
        advanceUntilIdle()

        assertEquals(emptyList(), viewModel.state.value.result.columns)
    }

    @Test
    fun `a block runs on the note a cell just wrote, before the scan`() = test {
        store.texts[DUNE] = BEFORE
        show()
        val version = viewModel.state.value.notesVersion

        viewModel.onIntent(
            QueryIntent.OnCellChange(DUNE, rating("1"))
        )

        advanceUntilIdle()

        val first = viewModel.resultOf(VaultQuery(columns = listOf("rating"))).rows.first()

        assertTrue(viewModel.state.value.notesVersion > version)

        assertEquals(
            rating("1"),
            first.cells.single()
        )
    }

    @Test
    fun `the vault's root is no folder to choose`() = test {
        val file = NoteFile(RelativePath("Inbox.md"), null, null)
        val inbox = NoteEntry(file, NoteMetadata.NONE)
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES + inbox))
        viewModel.onIntent(QueryIntent.OnShownChange(true))
        advanceUntilIdle()
        assertEquals(listOf("Books"), viewModel.state.value.catalog.folders)
    }

    @Test
    fun `clicking Save again and again leaves one block and says it is there`() = test {
        store.texts[DUNE] = "Dune\n"
        show()

        repeat(5) { viewModel.onIntent(QueryIntent.OnSave(DUNE)) }

        advanceUntilIdle()

        assertEquals(
            1,
            store
                .texts
                .getValue(DUNE)
                .split("```query")
                .size - 1
        )

        assertEquals(
            QueryNotice.AlreadySaved(DUNE),
            viewModel.state.value.notice
        )
    }

    @Test
    fun `a note about a save goes once the query changes`() = test {
        store.texts[DUNE] = "Dune\n"
        show()
        viewModel.onIntent(QueryIntent.OnSave(DUNE))
        advanceUntilIdle()
        viewModel.onIntent(QueryIntent.OnColumnToggle("rating"))
        advanceUntilIdle()
        assertEquals(null, viewModel.state.value.notice)
    }

    @Test
    fun `the result counts the vault's notes, not only those found`() = test {
        show()

        viewModel.onIntent(
            QueryIntent.OnFilterAdd(
                QueryFilter(
                    QueryCondition.MORE_THAN,
                    "rating",
                    "3"
                )
            )
        )

        advanceUntilIdle()

        assertEquals(
            1 to 2,
            viewModel.state.value.result.let {
                it.rows.size to it.total
            }
        )
    }

    @Test
    fun `the vault's change reaches the table`() = test {
        show()
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES.take(1)))
        advanceUntilIdle()
        assertEquals(listOf("Dune"), names())
    }

    @Test
    fun `filters are added, changed and removed, and the result follows each`() = test {
        show()

        val more = QueryFilter(
            QueryCondition.MORE_THAN,
            "rating",
            "3"
        )

        viewModel.onIntent(QueryIntent.OnFilterAdd(more))
        advanceUntilIdle()
        val added = names()

        viewModel.onIntent(
            QueryIntent.OnFilterChange(
                0,
                more.copy(value = "9")
            )
        )

        advanceUntilIdle()
        val changed = names()
        viewModel.onIntent(QueryIntent.OnFilterRemove(0))
        advanceUntilIdle()

        assertEquals(listOf("Dune"), added)

        assertEquals(emptyList(), changed)

        assertEquals(
            listOf("Dune", "Emma"),
            names()
        )
    }

    @Test
    fun `the query is kept for the next run, and read back from it`() = test {
        preferences.query = VaultQuery(columns = listOf("rating"))
        show()

        viewModel.onIntent(QueryIntent.OnSortChange(QuerySort("rating")))
        advanceUntilIdle()

        assertEquals(
            VaultQuery(
                sort = QuerySort("rating"),
                columns = listOf("rating")
            ),
            preferences.query
        )

        assertEquals(
            listOf("Emma", "Dune"),
            names()
        )
    }

    @Test
    fun `choosing a column keeps the ones shown until then, and choosing it again hides it`() = test {
        preferences.query = VaultQuery(sort = QuerySort("rating"))
        show()

        viewModel.onIntent(QueryIntent.OnColumnToggle("author"))
        advanceUntilIdle()
        val shown = viewModel.state.value.query.columns
        viewModel.onIntent(QueryIntent.OnColumnToggle("author"))
        advanceUntilIdle()

        assertEquals(
            listOf("rating", "author"),
            shown
        )

        assertEquals(listOf("rating"), viewModel.state.value.query.columns)
    }

    @Test
    fun `a cell writes its note, tells its editors and shows the value at once`() = test {
        preferences.query = VaultQuery(columns = listOf("rating"))
        store.texts[DUNE] = "---\nrating: 5\n---\nDune\n"
        show()
        val effects = mutableListOf<QueryEffect>()

        val collector = launch {
            viewModel.effects.collect { effects += it }
        }

        val changed = NoteProperty(
            "rating",
            PropertyValue.Number("4")
        )

        viewModel.onIntent(
            QueryIntent.OnCellChange(DUNE, changed)
        )

        advanceUntilIdle()
        collector.cancel()

        assertEquals(
            listOf("---\nrating: 4\n---\nDune\n", BEFORE),
            listOf(store.texts[DUNE], (effects.single() as NoteRewritten).original)
        )

        assertEquals(
            changed,
            viewModel.state.value.result.rows
                .first()
                .cells
                .single()
        )
    }

    @Test
    fun `a cell that cannot be written says so and keeps the old value`() = test {
        preferences.query = VaultQuery(columns = listOf("rating"))
        show()
        val before = viewModel.state.value.result

        viewModel.onIntent(
            QueryIntent.OnCellChange(
                DUNE,
                NoteProperty(
                    "rating",
                    PropertyValue.Number("4")
                )
            )
        )

        advanceUntilIdle()

        assertEquals(QueryNotice.WriteFailed, viewModel.state.value.notice)

        assertEquals(before, viewModel.state.value.result)
    }

    @Test
    fun `saving writes a block in the note and says where, until it is dismissed`() = test {
        preferences.query = VaultQuery(columns = listOf("rating"))
        store.texts[DUNE] = "Dune\n"
        show()

        viewModel.onIntent(QueryIntent.OnSave(DUNE))
        advanceUntilIdle()
        val notice = viewModel.state.value.notice
        viewModel.onIntent(QueryIntent.OnNoticeDismiss)

        assertEquals(
            "Dune\n\n```query\ncolumns: [rating]\n```\n",
            store.texts[DUNE]
        )

        assertEquals(
            QueryNotice.Saved(DUNE),
            notice
        )

        assertEquals(null, viewModel.state.value.notice)
    }

    @Test
    fun `a note chosen in the table opens`() = test {
        val effects = mutableListOf<QueryEffect>()

        val collector = launch {
            viewModel.effects.collect { effects += it }
        }

        viewModel.onIntent(QueryIntent.OnNoteOpen(DUNE))
        advanceUntilIdle()
        collector.cancel()

        assertEquals(
            listOf<QueryEffect>(QueryEffect.OpenNote(DUNE)),
            effects
        )
    }

    private companion object {
        const val BEFORE = "---\nrating: 5\n---\nDune\n"
    }
}
