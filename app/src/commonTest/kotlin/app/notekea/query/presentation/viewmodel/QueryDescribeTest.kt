package app.notekea.query.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.ModelReadiness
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

/** "Describe what you want" (3.8) in the Query tab: the model's query, checked against the vault. */
@OptIn(ExperimentalCoroutinesApi::class)
class QueryDescribeTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val preferences = KeptQuery()
    private val engine = FakeLlmEngine()
    private val readiness = FakeModelReadinessSource()
    private val viewModel by lazy {
        val apply = ApplyLinkUpdatesUseCase(noteContentStore = store)

        QueryViewModel(
            vaultPath = VAULT,
            runQuery = RunQueryUseCase(),
            buildCatalog = BuildQueryCatalogUseCase(),
            setProperty = SetPropertyUseCase(noteContentStore = store, applyLinkUpdates = apply),
            saveQuery = SaveQueryUseCase(store, apply, QueryYaml()),
            preferencesStore = preferences,
            translateQuery = TranslateQueryUseCase(
                llmEngine = engine,
                reader = GhostQueryJsonReader()
            ),
            localCalendar = FakeLocalCalendar(),
            clock = Clock.System,
            dispatchers = FakeAppDispatchers(dispatcher = testDispatcher),
            propertyPreferences = FakePropertyPreferencesStore(),
            createNote = CreateNotes.withoutProperties(operations = FakeNoteFileOperations()),
            modelReadiness = readiness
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

    @Test
    fun `a description fills the rules with the vault's spelling, and an unknown asks which was meant`() =
        test {
            show()

            engine.reply = { DESCRIBED }
            viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "books I rated 4 or more"))
            advanceUntilIdle()
            val filled = viewModel.state.value.query.filters

            engine.reply = { UNKNOWN }
            viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "books by stars"))
            advanceUntilIdle()
            val notice = viewModel.state.value.notice as? QueryNotice.UnknownProperty

            assertEquals(
                expected = listOf(
                    QueryFilter(
                        condition = QueryCondition.MORE_THAN,
                        property = "rating",
                        value = "3"
                    )
                ) to "stars",
                actual = filled to notice?.property
            )
        }

    @Test
    fun `an order by a property the vault lacks asks which was meant, instead of being left out`() =
        test {
            show()
            engine.reply = { BY_PRICE }
            viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "notes by price"))
            advanceUntilIdle()
            val notice = viewModel.state.value.notice as? QueryNotice.UnknownProperty
            assertEquals(expected = "price", actual = notice?.property)
        }

    // A review found: Fill stayed on "Filling the rules…" after any failure but the model's, Stop did
    // nothing, no model read "Try other words", and a wrong folder was told as a property, with "Did you mean ?".
    @Test
    fun `no model says where to get one, and any other failure ends the filling`() = test {
        show()
        engine.failure = LlmError.NoModel
        viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "books I rated 4 or more"))
        advanceUntilIdle()
        val noModel = viewModel.state.value.notice

        engine.failure = null
        engine.reply = { error("The catalog could not be read") }
        viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "books I rated 4 or more"))
        advanceUntilIdle()

        assertEquals(
            expected = listOf(QueryNotice.NoModel, QueryNotice.NotUnderstood, false),
            actual = viewModel.state.value.let { listOf(noModel, it.notice, it.isDescribing) }
        )
    }

    // Regression (the developer, 2026-12-18): the field took a description with a model that could not answer, and
    // not enough memory read "could not be turned into rules".
    @Test
    fun `while the model cannot answer nothing is described, and Choose a model opens its settings`() =
        test {
            readiness.readiness.value = ModelReadiness.NOT_ENOUGH_MEMORY
            show()
            val effects = mutableListOf<QueryEffect>()

            val collecting = launch {
                viewModel.effects.collect { effects += it }
            }

            engine.reply = { DESCRIBED }
            viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "books I rated 4 or more"))
            viewModel.onIntent(intent = QueryIntent.OnModelSettingsOpen)
            advanceUntilIdle()
            collecting.cancel()

            assertEquals(
                expected = listOf(
                    ModelReadiness.NOT_ENOUGH_MEMORY,
                    0,
                    null,
                    listOf(QueryEffect.OpenModelSettings)
                ),
                actual = viewModel.state.value.let {
                    listOf(it.model, engine.generated.size, it.notice, effects)
                }
            )
        }

    @Test
    fun `Stop leaves the rules as they were, and a wrong folder is told as a folder`() = test {
        show()
        engine.reply = { DESCRIBED }
        viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "books I rated 4 or more"))
        viewModel.onIntent(intent = QueryIntent.OnDescribeStop)
        advanceUntilIdle()
        val stopped = viewModel.state.value.query.filters to viewModel.state.value.isDescribing

        engine.reply = { IN_BOOKZ }
        viewModel.onIntent(intent = QueryIntent.OnDescribe(request = "notes in Bookz"))
        advanceUntilIdle()
        val notice = viewModel.state.value.notice as? QueryNotice.UnknownFolder

        assertEquals(
            expected = (emptyList<QueryFilter>() to false) to "Bookz",
            actual = stopped to notice?.folder
        )
    }

    private companion object {
        const val IN_BOOKZ =
            "{\"filters\":[{\"property\":\"\",\"condition\":\"in folder\",\"value\":\"Bookz\"}]}"
        const val BY_PRICE = "{\"filters\":[],\"sort\":\"price\"}"
        const val DESCRIBED =
            "{\"filters\":[{\"property\":\"Rating\",\"condition\":\"more than\",\"value\":\"3\"}]}"
        const val UNKNOWN =
            "{\"filters\":[{\"property\":\"stars\",\"condition\":\"is\",\"value\":\"5\"}]}"
    }
}
