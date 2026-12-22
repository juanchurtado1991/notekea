package app.notekea.query.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.notes.domain.CreateNotes
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.preferences.domain.FakePropertyPreferencesStore
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.query.data.GhostQueryJsonReader
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.SaveQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.viewmodel.QueryTestData.NOTES
import app.notekea.query.presentation.viewmodel.QueryTestData.VAULT
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.AfterTest
import kotlin.time.Clock

/** The query tab's ViewModel on fakes of the vault. */
internal fun queryViewModel(
    dispatchers: AppDispatchers,
    store: FakeNoteContentStore,
    properties: FakePropertyPreferencesStore = FakePropertyPreferencesStore(),
    preferences: KeptQuery = KeptQuery(),
    files: FakeNoteFileOperations = FakeNoteFileOperations(),
    engine: FakeLlmEngine = FakeLlmEngine(),
    readiness: FakeModelReadinessSource = FakeModelReadinessSource()
): QueryViewModel {
    val apply = ApplyLinkUpdatesUseCase(store)

    return QueryViewModel(
        VAULT,
        RunQueryUseCase(),
        BuildQueryCatalogUseCase(),
        SetPropertyUseCase(store, apply),
        SaveQueryUseCase(store, apply, QueryYaml()),
        preferences,
        TranslateQueryUseCase(engine, GhostQueryJsonReader()),
        FakeLocalCalendar(),
        Clock.System,
        dispatchers,
        properties,
        CreateNotes.withoutProperties(files),
        readiness
    )
}

/** The query tab on fakes of the vault, whose settings start as [initial] says. */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class QueryViewModelTestBase(
    initial: PropertyPreferences = PropertyPreferences()
) : ViewModelTestBase() {
    protected val store = FakeNoteContentStore()
    protected val files = FakeNoteFileOperations()
    protected val preferences = KeptQuery()
    protected val properties = FakePropertyPreferencesStore(initial)
    protected val engine = FakeLlmEngine()
    protected val readiness = FakeModelReadinessSource()

    protected val viewModel by lazy {
        queryViewModel(FakeAppDispatchers(testDispatcher), store, properties, preferences, files, engine, readiness)
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    protected fun TestScope.show() {
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES))
        viewModel.onIntent(QueryIntent.OnShownChange(true))
        advanceUntilIdle()
    }
}
